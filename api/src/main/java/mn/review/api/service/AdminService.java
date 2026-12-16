package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.common.Catalog;
import mn.review.api.domain.*;
import mn.review.api.repository.*;
import mn.review.api.scoring.Ahp;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

import static mn.review.api.common.Catalog.trim;

/**
 * Админы үйлдлүүд: UC-12 хүсэлт шийдвэрлэх, UC-13 мэдээлэл хянах, UC-14 шалгуурын жин тохируулах,
 * UC-16 хэрэглэгчийн эрх хязгаарлах, байгууллага болон хориотой үгийн жагсаалт удирдах.
 */
@Service
public class AdminService {
    private final CompanyRepository companies;
    private final CompanyRequestRepository requests;
    private final UserRepository users;
    private final ReviewRepository reviews;
    private final SalaryReportRepository salaries;
    private final InterviewRepository interviews;
    private final CriterionRepository criteria;
    private final BannedWordRepository banned;
    private final StorageService storage;
    private final CryptoService crypto;
    private final ScoreService scores;

    public AdminService(CompanyRepository companies, CompanyRequestRepository requests, UserRepository users,
                        ReviewRepository reviews, SalaryReportRepository salaries, InterviewRepository interviews,
                        CriterionRepository criteria, BannedWordRepository banned, StorageService storage,
                        CryptoService crypto, ScoreService scores) {
        this.companies = companies;
        this.requests = requests;
        this.users = users;
        this.reviews = reviews;
        this.salaries = salaries;
        this.interviews = interviews;
        this.criteria = criteria;
        this.banned = banned;
        this.storage = storage;
        this.crypto = crypto;
        this.scores = scores;
    }

    // ---------- Тойм ----------

    public record Counts(long pendingRequests, long disputed) {
    }

    @Transactional(readOnly = true)
    public Counts counts() {
        return new Counts(requests.findByStatusAndEmailVerifiedTrueOrderByCreatedAtAsc(RequestStatus.PENDING).size(),
                reviews.countByStatus(ContentStatus.DISPUTED) + salaries.countByStatus(ContentStatus.DISPUTED) + interviews.countByStatus(ContentStatus.DISPUTED));
    }

    // ---------- UC-12 ----------

    public record AdminRequest(UUID id, String companyName, String registerNumber, String industry, String location,
                               String website, String officialEmail, Instant registryIssuedAt, AuthDocType authDocType,
                               String registryDocPath, String authDocPath, RequestStatus status, String rejectReason,
                               Instant createdAt, Instant decidedAt, String existingCompanyName, String existingCompanySlug) {
        static AdminRequest of(CompanyRequest r) {
            Company c = r.getCompany();
            return new AdminRequest(r.getId(), r.getCompanyName(), r.getRegisterNumber(), r.getIndustry(), r.getLocation(),
                    r.getWebsite(), r.getOfficialEmail(), r.getRegistryIssuedAt(), r.getAuthDocType(), r.getRegistryDocPath(),
                    r.getAuthDocPath(), r.getStatus(), r.getRejectReason(), r.getCreatedAt(), r.getDecidedAt(),
                    c == null ? null : c.getName(), c == null ? null : c.getSlug());
        }
    }

    public record Requests(List<AdminRequest> pending, List<AdminRequest> decided) {
    }

    @Transactional(readOnly = true)
    public Requests requests() {
        List<AdminRequest> pending = requests.findByStatusAndEmailVerifiedTrueOrderByCreatedAtAsc(RequestStatus.PENDING).stream().map(AdminRequest::of).toList();
        List<AdminRequest> decided = requests.findAll(Sort.by(Sort.Order.desc("decidedAt").nullsLast())).stream()
                .filter(r -> r.getStatus() != RequestStatus.PENDING).limit(20).map(AdminRequest::of).toList();
        return new Requests(pending, decided);
    }

    /** Хаалттай баримт зөвхөн хүлээгдэж буй хүсэлтэд хамаарах үед л админд харагдана. */
    @Transactional(readOnly = true)
    public java.nio.file.Path requestFile(UUID requestId, String which) {
        CompanyRequest r = requests.findById(requestId).orElseThrow(() -> ApiException.notFound("Хүсэлт олдсонгүй."));
        String path = "auth".equals(which) ? r.getAuthDocPath() : r.getRegistryDocPath();
        if (path == null) throw ApiException.notFound("Баримт устгагдсан байна.");
        return storage.resolve(StorageService.Bucket.PRIVATE, path);
    }

    private String uniqueSlug(String name) {
        String base = Catalog.slugify(name);
        if (base.isEmpty()) base = "company";
        String slug = base;
        for (int i = 2; companies.existsBySlug(slug); i++) slug = base + "-" + i;
        return slug;
    }

    /** Зөвшөөрвөл байгууллагыг үүсгэж (эсвэл баталгаажуулж) хүсэлт гаргагчид төлөөлөгчийн эрх олгоно. Аль ч тохиолдолд баримтыг устгана. */
    @Transactional
    public String decide(UUID id, boolean approve, String rawReason) {
        CompanyRequest r = requests.findById(id).filter(x -> x.getStatus() == RequestStatus.PENDING)
                .orElseThrow(() -> ApiException.notFound("Хүсэлт олдсонгүй эсвэл шийдвэрлэгдсэн байна."));
        String reason = trim(rawReason);
        String registry = r.getRegistryDocPath(), auth = r.getAuthDocPath();
        if (!approve) {
            if (reason.length() < 5) throw ApiException.bad("Татгалзах шалтгааныг бичнэ үү.", "reason");
            r.setStatus(RequestStatus.REJECTED);
            r.setRejectReason(reason);
        } else {
            if (r.getUser() == null) throw ApiException.bad("Хүсэлт гаргагч бүртгэлээ устгасан байна.");
            Optional<Company> dupe = companies.findByRegisterNumber(r.getRegisterNumber())
                    .filter(c -> r.getCompany() == null || !c.getId().equals(r.getCompany().getId()));
            if (dupe.isPresent())
                throw ApiException.conflict("Регистрийн дугаар " + r.getRegisterNumber() + " өөр байгууллагад (" + dupe.get().getName() + ") бүртгэлтэй байна.");
            String domain = r.getOfficialEmail().substring(r.getOfficialEmail().indexOf('@') + 1);
            Company c = r.getCompany();
            if (c == null) {
                c = new Company();
                c.setName(r.getCompanyName());
                c.setSlug(uniqueSlug(r.getCompanyName()));
                c.setIndustry(r.getIndustry());
                c.setLocation(r.getLocation());
                c.setWebsite(r.getWebsite());
            }
            c.setRegisterNumber(r.getRegisterNumber());
            c.setEmailDomain(domain);
            c.setVerified(true);
            c.setActive(true);
            c = companies.save(c);
            User u = r.getUser();
            u.setRole(Role.COMPANY_REP);
            u.setCompany(c);
            r.setCompany(c);
            r.setStatus(RequestStatus.APPROVED);
        }
        r.setDecidedAt(Instant.now());
        r.setRegistryDocPath(null);
        r.setAuthDocPath(null);
        storage.delete(registry);
        storage.delete(auth);
        return approve ? "Хүсэлтийг зөвшөөрлөө. Баримтыг устгалаа." : "Хүсэлтийг татгалзлаа. Баримтыг устгалаа.";
    }

    // ---------- UC-13 ----------

    public record Disputed<T>(String companyName, String companySlug, T entry) {
    }

    public record Queue(List<Disputed<ReviewDto>> reviews, List<Disputed<SalaryDto>> salaries, List<Disputed<InterviewDto>> interviews) {
    }

    @Transactional(readOnly = true)
    public Queue queue() {
        return new Queue(
                reviews.findByStatusOrderByCreatedAtAsc(ContentStatus.DISPUTED).stream()
                        .map(r -> new Disputed<>(r.getCompany().getName(), r.getCompany().getSlug(), ReviewDto.of(r, false))).toList(),
                salaries.findByStatusOrderByCreatedAtAsc(ContentStatus.DISPUTED).stream()
                        .map(s -> new Disputed<>(s.getCompany().getName(), s.getCompany().getSlug(), SalaryDto.of(s))).toList(),
                interviews.findByStatusOrderByCreatedAtAsc(ContentStatus.DISPUTED).stream()
                        .map(i -> new Disputed<>(i.getCompany().getName(), i.getCompany().getSlug(), InterviewDto.of(i))).toList());
    }

    /**
     * Маргаантай мэдээллийг нийтлэх (publish), хүчингүй болгох (invalid) эсвэл хүчингүй болгоод зохиогчийн эрхийг хаах (block).
     * Зохиогчийг author_key-ийг хэрэглэгч бүрээр дахин тооцож олно.
     */
    @Transactional
    public String moderate(String kind, UUID id, String decision) {
        if (!List.of("publish", "invalid", "block").contains(decision)) throw ApiException.bad("Шийдвэр буруу.");
        ContentStatus status = "publish".equals(decision) ? ContentStatus.PUBLISHED : ContentStatus.INVALID;
        UUID companyId;
        String authorKey;
        switch (kind) {
            case "review" -> {
                Review r = reviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                r.setStatus(status);
                r.setFlagReason(null);
                companyId = r.getCompany().getId();
                authorKey = r.getAuthorKey();
            }
            case "salary" -> {
                SalaryReport s = salaries.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                s.setStatus(status);
                s.setFlagReason(null);
                companyId = s.getCompany().getId();
                authorKey = s.getAuthorKey();
            }
            case "interview" -> {
                InterviewExperience i = interviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                i.setStatus(status);
                i.setFlagReason(null);
                companyId = i.getCompany().getId();
                authorKey = i.getAuthorKey();
            }
            default -> throw ApiException.bad("Төрөл буруу.");
        }
        boolean blocked = false;
        if ("block".equals(decision)) {
            Optional<User> author = users.findAll().stream().filter(u -> crypto.authorKey(u.getId(), companyId).equals(authorKey)).findFirst();
            if (author.isPresent()) {
                author.get().setBlocked(true);
                blocked = true;
            }
        }
        if ("review".equals(kind)) {
            reviews.flush();
            scores.recalc(companyId);
        }
        if ("publish".equals(decision)) return "Нийтэллээ.";
        if (blocked) return "Хүчингүй болгож, зохиогчийн эрхийг хаалаа.";
        if ("block".equals(decision)) return "Хүчингүй болголоо. Зохиогч бүртгэлээ устгасан байна.";
        return "Хүчингүй болголоо. Оноонд тооцохгүй.";
    }

    // ---------- UC-16 ----------

    public record Users(List<UserDto> blocked, List<UserDto> reps, long admins, long total) {
    }

    @Transactional(readOnly = true)
    public Users users() {
        List<User> all = users.findAll(Sort.by(Sort.Order.desc("createdAt")));
        return new Users(all.stream().filter(User::isBlocked).limit(50).map(UserDto::of).toList(),
                all.stream().filter(u -> u.getRole() == Role.COMPANY_REP).map(UserDto::of).toList(),
                all.stream().filter(u -> u.getRole() == Role.ADMIN).count(), all.size());
    }

    @Transactional(readOnly = true)
    public UserDto user(UUID id) {
        return users.findById(id).map(UserDto::of).orElseThrow(() -> ApiException.notFound("Хэрэглэгч олдсонгүй."));
    }

    @Transactional(readOnly = true)
    public UserDto findByPhone(String rawPhone) {
        String phone = CryptoService.normalizePhone(rawPhone);
        if (phone == null) throw ApiException.bad("Утасны дугаар буруу.", "phone");
        return users.findByPhoneHash(crypto.phoneHash(phone)).map(UserDto::of)
                .orElseThrow(() -> ApiException.notFound("Ийм дугаартай хэрэглэгч алга."));
    }

    @Transactional
    public UserDto setBlocked(User me, UUID id, boolean blocked) {
        if (me.getId().equals(id)) throw ApiException.bad("Өөрийгөө хааж болохгүй.");
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Хэрэглэгч олдсонгүй."));
        u.setBlocked(blocked);
        return UserDto.of(u);
    }

    @Transactional
    public UserDto revokeRep(UUID id) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Хэрэглэгч олдсонгүй."));
        if (u.getRole() == Role.COMPANY_REP) {
            u.setRole(Role.USER);
            u.setCompany(null);
        }
        return UserDto.of(u);
    }

    // ---------- UC-14 ----------

    public record CriteriaSaved(List<CriterionDto> criteria, double lambdaMax, double ci, double cr, int recalculated) {
    }

    /** Хос харьцуулалтын матрицаас AHP жин тооцож, CR &lt; 0.1 үед л хадгалаад бүх байгууллагын оноог дахин тооцно. */
    @Transactional
    public CriteriaSaved saveCriteria(double[][] matrix) {
        List<Criterion> list = criteria.findAllByOrderBySortOrderAsc();
        int n = list.size();
        if (matrix == null || matrix.length != n || Arrays.stream(matrix).anyMatch(r -> r == null || r.length != n))
            throw ApiException.bad("Матриц буруу байна.", "matrix");
        Ahp.Result res;
        try {
            res = Ahp.compute(matrix);
        } catch (IllegalArgumentException e) {
            throw ApiException.bad("Матриц буруу байна.", "matrix");
        }
        if (!res.consistent())
            throw ApiException.bad(String.format(Locale.ROOT, "Нийцлийн харьцаа CR = %.3f ≥ 0.1. Харьцуулалтаа засна уу.", res.cr()), "matrix");
        for (int i = 0; i < n; i++) {
            list.get(i).setWeight(res.weights()[i]);
            list.get(i).setPairwise(matrix[i].clone());
        }
        criteria.saveAllAndFlush(list);
        int count = scores.recalcAll();
        return new CriteriaSaved(list.stream().map(CriterionDto::of).toList(), res.lambdaMax(), res.ci(), res.cr(), count);
    }

    // ---------- Байгууллага ----------

    @Transactional(readOnly = true)
    public List<CompanyDto> companies() {
        return companies.findAllByOrderByNameAsc().stream().map(CompanyDto::of).toList();
    }

    public record NewCompany(String name, String industry, String location, String registerNumber, String size) {
    }

    @Transactional
    public CompanyDto addCompany(NewCompany f) {
        String name = trim(f.name()), industry = trim(f.industry()), location = trim(f.location());
        String reg = Catalog.blankToNull(f.registerNumber());
        if (name.length() < 2) throw ApiException.bad("Нэр оруулна уу.", "name");
        if (!Catalog.INDUSTRIES.contains(industry) || !Catalog.LOCATIONS.contains(location)) throw ApiException.bad("Салбар, байршлаа сонгоно уу.", "industry", "location");
        if (reg != null && !reg.matches("\\d{7}")) throw ApiException.bad("Регистрийн дугаар 7 оронтой.", "registerNumber");
        if (reg != null && companies.findByRegisterNumber(reg).isPresent()) throw ApiException.conflict("Энэ регистрийн дугаартай байгууллага бүртгэлтэй байна.");
        Company c = new Company();
        c.setName(name);
        c.setIndustry(industry);
        c.setLocation(location);
        c.setRegisterNumber(reg);
        c.setSize(Catalog.blankToNull(f.size()));
        c.setSlug(uniqueSlug(name));
        return CompanyDto.of(companies.save(c));
    }

    @Transactional
    public CompanyDto toggleActive(UUID id) {
        Company c = companies.findById(id).orElseThrow(() -> ApiException.notFound("Байгууллага олдсонгүй."));
        c.setActive(!c.isActive());
        return CompanyDto.of(c);
    }

    // ---------- Хориотой үг ----------

    public record Word(UUID id, String word) {
    }

    @Transactional(readOnly = true)
    public List<Word> words() {
        return banned.findAllByOrderByWordAsc().stream().map(w -> new Word(w.getId(), w.getWord())).toList();
    }

    @Transactional
    public Word addWord(String raw) {
        String word = trim(raw).toLowerCase(Locale.ROOT);
        if (word.length() < 2) throw ApiException.bad("Үг хэт богино.", "word");
        BannedWord w = banned.findByWord(word).orElseGet(() -> {
            BannedWord b = new BannedWord();
            b.setWord(word);
            return banned.save(b);
        });
        return new Word(w.getId(), w.getWord());
    }

    @Transactional
    public void removeWord(UUID id) {
        banned.deleteById(id);
    }
}
