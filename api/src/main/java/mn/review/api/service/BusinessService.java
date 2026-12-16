package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.common.Catalog;
import mn.review.api.config.AppProperties;
import mn.review.api.domain.*;
import mn.review.api.repository.*;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.*;

import static mn.review.api.common.Catalog.trim;

/** UC-09 Байгууллага бүртгүүлэх, UC-10 Мэдээлэл засах, UC-11 Үнэлгээнд хариу бичих. */
@Service
public class BusinessService {
    public static final long MAX_DOC = 5L * 1024 * 1024;
    public static final long MAX_LOGO = 1024L * 1024;
    private static final ZoneId UB = ZoneId.of("Asia/Ulaanbaatar");

    private final CompanyRepository companies;
    private final CompanyRequestRepository requests;
    private final ReviewRepository reviews;
    private final CompanyResponseRepository responses;
    private final BannedWordRepository banned;
    private final StorageService storage;
    private final CryptoService crypto;
    private final NotificationService notify;
    private final AppProperties props;

    public BusinessService(CompanyRepository companies, CompanyRequestRepository requests, ReviewRepository reviews,
                           CompanyResponseRepository responses, BannedWordRepository banned, StorageService storage,
                           CryptoService crypto, NotificationService notify, AppProperties props) {
        this.companies = companies;
        this.requests = requests;
        this.reviews = reviews;
        this.responses = responses;
        this.banned = banned;
        this.storage = storage;
        this.crypto = crypto;
        this.notify = notify;
        this.props = props;
    }

    public record RegisterForm(String companyId, String companyName, String registerNumber, String industry,
                               String location, String website, String officialEmail, String registryIssuedAt,
                               String authDocType) {
    }

    public record EmailCode(UUID requestId, String token, String email, String devCode) {
    }

    public record RequestDto(UUID id, String companyName, String registerNumber, RequestStatus status, String rejectReason,
                             boolean emailVerified, Instant createdAt, Instant decidedAt, String companySlug) {
        public static RequestDto of(CompanyRequest r) {
            return new RequestDto(r.getId(), r.getCompanyName(), r.getRegisterNumber(), r.getStatus(), r.getRejectReason(),
                    r.isEmailVerified(), r.getCreatedAt(), r.getDecidedAt(), r.getCompany() == null ? null : r.getCompany().getSlug());
        }
    }

    /** Идэвхгүй байгууллагыг оруулан нэр эсвэл регистрийн дугаараар хайна. */
    @Transactional(readOnly = true)
    public List<CompanyDto> lookup(String raw) {
        String q = trim(raw).toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.of();
        return companies.findAllByOrderByNameAsc().stream()
                .filter(c -> c.getName().toLowerCase(Locale.ROOT).contains(q) || q.equals(c.getRegisterNumber()))
                .limit(10).map(CompanyDto::of).toList();
    }

    @Transactional(readOnly = true)
    public CompanyDto lookupOne(UUID id) {
        return companies.findById(id).map(CompanyDto::of).orElseThrow(() -> ApiException.notFound("Байгууллага олдсонгүй."));
    }

    private static void checkFile(MultipartFile f, String name, Set<String> types, long max, String typeMsg, String sizeMsg) {
        if (f == null || f.isEmpty()) throw ApiException.bad(name + " файлаа хавсаргана уу.");
        if (!types.contains(f.getContentType())) throw ApiException.bad(name + ": " + typeMsg);
        if (f.getSize() > max) throw ApiException.bad(name + ": " + sizeMsg);
    }

    /** Хүсэлт гаргах: баримтыг хаалттай санд хадгалж, албан ёсны и-мэйл рүү баталгаажуулах код илгээнэ. */
    @Transactional
    public EmailCode register(User user, RegisterForm f, MultipartFile registryDoc, MultipartFile authDoc) {
        if (user.getRole() != Role.USER) throw ApiException.bad("Та аль хэдийн байгууллагын төлөөлөгч эсвэл админ эрхтэй байна.");
        if (requests.findFirstByUserIdAndStatusAndEmailVerifiedTrue(user.getId(), RequestStatus.PENDING).isPresent())
            throw ApiException.bad("Таны өмнөх хүсэлт шийдвэрлэгдэж байна.");

        Company existing = null;
        if (f.companyId() != null && !f.companyId().isBlank()) {
            try {
                existing = companies.findById(UUID.fromString(f.companyId().trim())).orElse(null);
            } catch (IllegalArgumentException ignored) {
            }
            if (existing == null) throw ApiException.notFound("Байгууллага олдсонгүй.");
            if (existing.isVerified()) throw ApiException.bad("Энэ байгууллага аль хэдийн төлөөлөгчтэй байна. Админтай холбогдоно уу.");
        }
        String companyName = existing != null ? existing.getName() : trim(f.companyName());
        String registerNumber = trim(f.registerNumber());
        String industry = existing != null ? existing.getIndustry() : trim(f.industry());
        String location = existing != null ? existing.getLocation() : trim(f.location());
        String website = Catalog.blankToNull(f.website());
        String email = trim(f.officialEmail()).toLowerCase(Locale.ROOT);

        if (companyName.length() < 2) throw ApiException.bad("Байгууллагын нэрээ оруулна уу.", "companyName");
        if (!registerNumber.matches("\\d{7}")) throw ApiException.bad("Регистрийн дугаар 7 оронтой тоо байна.", "registerNumber");
        if (!Catalog.INDUSTRIES.contains(industry) || !Catalog.LOCATIONS.contains(location)) throw ApiException.bad("Салбар, байршлаа сонгоно уу.", "industry", "location");
        if (website != null && !Catalog.isWebsite(website)) throw ApiException.bad("Вэб хаяг https://... хэлбэртэй байна.", "website");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw ApiException.bad("Албан ёсны и-мэйл хаягаа зөв оруулна уу.", "officialEmail");
        if (email.matches(".*@(gmail|yahoo|hotmail|outlook|icloud|mail)\\..*")) throw ApiException.bad("Хувийн биш, байгууллагын домэйнтэй и-мэйл хаяг оруулна уу.", "officialEmail");
        Instant issued;
        try {
            issued = LocalDate.parse(trim(f.registryIssuedAt())).atStartOfDay(UB).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.bad("Лавлагааны огноог зөв оруулна уу.", "registryIssuedAt");
        }
        Instant now = Instant.now();
        if (issued.isAfter(now.plus(Duration.ofDays(1)))) throw ApiException.bad("Лавлагааны огноог зөв оруулна уу.", "registryIssuedAt");
        if (issued.isBefore(now.minus(Duration.ofDays(30)))) throw ApiException.bad("Лавлагаа 30 хоногоос хуучин байна. e-Mongolia-гаас шинээр авна уу.", "registryIssuedAt");
        AuthDocType docType;
        try {
            docType = AuthDocType.valueOf(trim(f.authDocType()));
        } catch (IllegalArgumentException e) {
            throw ApiException.bad("Эрхийн баримтын төрлөө сонгоно уу.", "authDocType");
        }
        String docMsg = "зөвхөн PDF, JPG, PNG файл хүлээн авна.", sizeMsg = "файлын хэмжээ 5MB-аас хэтрэхгүй байх ёстой.";
        checkFile(registryDoc, "Улсын бүртгэлийн лавлагаа", StorageService.DOC_TYPES, MAX_DOC, docMsg, sizeMsg);
        checkFile(authDoc, docType == AuthDocType.ID_CARD ? "Иргэний үнэмлэх" : "Итгэмжлэл", StorageService.DOC_TYPES, MAX_DOC, docMsg, sizeMsg);

        String folder = "requests/" + user.getId();
        CompanyRequest r = new CompanyRequest();
        r.setUser(user);
        r.setCompany(existing);
        r.setCompanyName(companyName);
        r.setRegisterNumber(registerNumber);
        r.setIndustry(industry);
        r.setLocation(location);
        r.setWebsite(website);
        r.setOfficialEmail(email);
        r.setRegistryIssuedAt(issued);
        r.setAuthDocType(docType);
        r.setRegistryDocPath(storage.save(StorageService.Bucket.PRIVATE, folder, registryDoc));
        r.setAuthDocPath(storage.save(StorageService.Bucket.PRIVATE, folder, authDoc));
        r = requests.save(r);

        String code = crypto.randomCode();
        notify.sendEmail(email, "Байгууллага баталгаажуулах код", "Таны баталгаажуулах код: " + code);
        String token = crypto.signToken(Map.of("r", r.getId().toString(), "c", crypto.codeHash(r.getId().toString(), code), "purpose", "company-email"), 30 * 60);
        return new EmailCode(r.getId(), token, email, notify.isMock() ? code : null);
    }

    /** И-мэйлээр ирсэн кодыг шалгаж, хүсэлтийг админы жагсаалтад оруулна. */
    @Transactional
    public RequestDto verifyEmail(User user, UUID requestId, String rawCode, String token) {
        String code = trim(rawCode);
        Map<String, Object> data = crypto.verifyToken(token);
        if (data == null || !"company-email".equals(data.get("purpose")) || !requestId.toString().equals(data.get("r"))
                || !Objects.equals(data.get("c"), crypto.codeHash(requestId.toString(), code)))
            throw ApiException.bad("Код буруу байна.", "code");
        CompanyRequest r = requests.findById(requestId).filter(x -> x.getUser() != null && x.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> ApiException.notFound("Хүсэлт олдсонгүй."));
        r.setEmailVerified(true);
        return RequestDto.of(r);
    }

    @Transactional(readOnly = true)
    public List<RequestDto> myRequests(User user) {
        return requests.findByUserIdOrderByCreatedAtDesc(user.getId()).stream().filter(CompanyRequest::isEmailVerified).map(RequestDto::of).toList();
    }

    private Company repCompany(User user) {
        if (user.getCompany() == null) throw ApiException.bad("Байгууллага холбогдоогүй байна.");
        return companies.findById(user.getCompany().getId()).orElseThrow();
    }

    public record Dashboard(CompanyDto company, List<ReviewDto> reviews, long unanswered) {
    }

    /** Төлөөлөгчийн самбар: байгууллагын нийтлэгдсэн үнэлгээнүүд (хариутай, хариугүй). */
    @Transactional(readOnly = true)
    public Dashboard dashboard(User user, boolean onlyUnanswered) {
        Company c = repCompany(user);
        List<Review> all = reviews.findByCompanyIdAndStatusOrderByCreatedAtDesc(c.getId(), ContentStatus.PUBLISHED);
        long unanswered = all.stream().filter(r -> r.getResponse() == null).count();
        List<ReviewDto> items = all.stream().filter(r -> !onlyUnanswered || r.getResponse() == null).limit(50).map(r -> ReviewDto.of(r, true)).toList();
        return new Dashboard(CompanyDto.of(c), items, unanswered);
    }

    /** UC-10: тайлбар, вэб хаяг, лого. Нэр, регистр, оноог төлөөлөгч өөрчлөх боломжгүй. */
    @Transactional
    public CompanyDto updateInfo(User user, String description, String website, MultipartFile logo) {
        Company c = repCompany(user);
        String desc = trim(description), web = Catalog.blankToNull(website);
        if (desc.length() > 2000) throw ApiException.bad("Тайлбар 2000 тэмдэгтээс хэтрэхгүй.", "description");
        if (web != null && !Catalog.isWebsite(web)) throw ApiException.bad("Вэб хаяг https://... хэлбэртэй байна.", "website");
        if (logo != null && !logo.isEmpty()) {
            if (!StorageService.LOGO_TYPES.contains(logo.getContentType())) throw ApiException.bad("Лого: зөвхөн JPG, PNG, WEBP зураг.", "logo");
            if (logo.getSize() > MAX_LOGO) throw ApiException.bad("Логоны хэмжээ 1MB-аас хэтрэхгүй.", "logo");
            String name = storage.save(StorageService.Bucket.PUBLIC, "logos/" + c.getId(), logo);
            c.setLogoUrl(props.publicBaseUrl() + "/files/public/" + name);
        }
        c.setDescription(desc.isEmpty() ? null : desc);
        c.setWebsite(web);
        return CompanyDto.of(c);
    }

    private Review ownReview(User user, UUID reviewId) {
        Company c = repCompany(user);
        return reviews.findById(reviewId)
                .filter(r -> r.getCompany().getId().equals(c.getId()) && r.getStatus() == ContentStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Үнэлгээ олдсонгүй."));
    }

    /** UC-11: үнэлгээнд олон нийтэд нээлттэй хариу бичих эсвэл засах. Хариуг мөн шүүлтүүрээр шалгана. */
    @Transactional
    public ResponseDto saveResponse(User user, UUID reviewId, String rawBody) {
        Review review = ownReview(user, reviewId);
        String body = trim(rawBody);
        if (body.length() < 5 || body.length() > 2000) throw ApiException.bad("Хариу 5–2000 тэмдэгттэй байна.", "body");
        ContentFilter.Result check = ContentFilter.check(body, banned.findAll().stream().map(BannedWord::getWord).toList());
        if (!check.ok())
            throw ApiException.bad("Хариунд " + String.join(", ", check.reasons()).toLowerCase(Locale.ROOT) + " илэрлээ (" + String.join(", ", check.matches()) + "). Засаад дахин илгээнэ үү.", "body");
        CompanyResponse r = responses.findByReviewId(review.getId()).orElseGet(() -> {
            CompanyResponse n = new CompanyResponse();
            n.setReview(review);
            n.setCompany(review.getCompany());
            return n;
        });
        r.setUser(user);
        r.setBody(body);
        r = responses.save(r);
        return new ResponseDto(r.getBody(), r.getCreatedAt());
    }

    @Transactional
    public void deleteResponse(User user, UUID reviewId) {
        Review review = ownReview(user, reviewId);
        responses.deleteByReviewId(review.getId());
    }
}
