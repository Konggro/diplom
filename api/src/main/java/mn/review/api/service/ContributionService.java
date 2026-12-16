package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.common.Catalog;
import mn.review.api.domain.*;
import mn.review.api.repository.*;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static mn.review.api.common.Catalog.trim;

/**
 * UC-04 Байгууллагыг үнэлэх, UC-05 Цалин оруулах, UC-06 Ярилцлагын туршлага оруулах, UC-07 засах.
 * Нэг хэрэглэгч нэг байгууллагад жилд нэг удаа мэдээлэл оруулна: шинээр оруулахад өмнөх 12 сарынх архивлагдана.
 */
@Service
public class ContributionService {
    public static final List<ContentStatus> OPEN = List.of(ContentStatus.PUBLISHED, ContentStatus.DISPUTED);
    private static final Duration YEAR = Duration.ofDays(365);

    private final CompanyRepository companies;
    private final CriterionRepository criteria;
    private final ReviewRepository reviews;
    private final SalaryReportRepository salaries;
    private final InterviewRepository interviews;
    private final BannedWordRepository banned;
    private final CryptoService crypto;
    private final ScoreService scores;
    private final UserRepository users;

    public ContributionService(CompanyRepository companies, CriterionRepository criteria, ReviewRepository reviews,
                               SalaryReportRepository salaries, InterviewRepository interviews, BannedWordRepository banned,
                               CryptoService crypto, ScoreService scores, UserRepository users) {
        this.companies = companies;
        this.criteria = criteria;
        this.reviews = reviews;
        this.salaries = salaries;
        this.interviews = interviews;
        this.banned = banned;
        this.crypto = crypto;
        this.scores = scores;
        this.users = users;
    }

    // ---------- Хүсэлтийн бүтэц ----------

    public record ReviewRequest(Map<String, Integer> ratings, String jobTitle, EmploymentStatus employmentStatus,
                                String pros, String cons, Boolean anonymous, String displayName) {
    }

    public record SalaryRequest(String jobCategory, String experience, Long monthlySalary, ContractType contractType,
                                Integer contractMonths, Integer probationMonths, Boolean hasPenaltyClause, String extraDuties) {
    }

    public record InterviewRequest(String position, String stages, String questions, Integer difficulty,
                                   InterviewResult result, Boolean anonymous, String displayName) {
    }

    /** Нийтлэгдсэн эсэх (PUBLISHED) эсвэл админы шалгалтад орсон эсэх (DISPUTED). */
    public record Saved(UUID id, ContentStatus status, String message) {
    }

    /** Мэдээлэл оруулах маягтын эхний төлөв: засах мэдээлэл ба энэ жил оруулсан огноо. */
    public record Context(CompanyDto company, Object existing, Instant thisYear, String displayName, List<CriterionDto> criteria) {
    }

    // ---------- Туслах ----------

    private Company activeCompany(String slug) {
        Company c = companies.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Байгууллага олдсонгүй."));
        if (!c.isActive()) throw ApiException.bad("Байгууллага олдсонгүй эсвэл баталгаажаагүй байна.");
        return c;
    }

    private List<String> bannedWords() {
        return banned.findAll().stream().map(BannedWord::getWord).toList();
    }

    private Instant since() {
        return Instant.now().minus(YEAR);
    }

    /** Нэрээ харуулах үед харагдах нэрийг шалгаж хэрэглэгчийн бүртгэлд хадгална. */
    private String displayNameFor(User user, boolean anonymous, String raw) {
        if (anonymous) return null;
        String name = trim(raw);
        if (name.length() < 2 || name.length() > 40)
            throw ApiException.bad("Нэрээ харуулах бол 2–40 тэмдэгттэй харагдах нэр оруулна уу.", "displayName");
        user.setDisplayName(name);
        users.save(user);
        return name;
    }

    private static String filterMessage(boolean ok, String published) {
        return ok ? published : "Таны бичвэрт хувийн мэдээлэл эсвэл хориотой үг илэрсэн тул админ шалгасны дараа нийтлэгдэнэ.";
    }

    // ---------- Маягтын төлөв ----------

    @Transactional(readOnly = true)
    public Context context(User user, String slug, String kind, UUID editId) {
        Company c = companies.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Байгууллага олдсонгүй."));
        String key = crypto.authorKey(user.getId(), c.getId());
        Object existing = null;
        Instant thisYear = null;
        switch (kind) {
            case "review" -> {
                if (editId != null) existing = reviews.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN).map(r -> ReviewDto.of(r, false))
                        .orElseThrow(() -> ApiException.notFound("Засах үнэлгээ олдсонгүй."));
                else thisYear = reviews.findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(c.getId(), key, OPEN, since()).map(Review::getCreatedAt).orElse(null);
            }
            case "salary" -> {
                if (editId != null) existing = salaries.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN).map(SalaryDto::of)
                        .orElseThrow(() -> ApiException.notFound("Засах мэдээлэл олдсонгүй."));
                else thisYear = salaries.findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(c.getId(), key, OPEN, since()).map(SalaryReport::getCreatedAt).orElse(null);
            }
            case "interview" -> {
                if (editId != null) existing = interviews.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN).map(InterviewDto::of)
                        .orElseThrow(() -> ApiException.notFound("Засах мэдээлэл олдсонгүй."));
                else thisYear = interviews.findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(c.getId(), key, OPEN, since()).map(InterviewExperience::getCreatedAt).orElse(null);
            }
            default -> throw ApiException.bad("Төрөл буруу.");
        }
        return new Context(CompanyDto.of(c), existing, thisYear, user.getDisplayName(),
                criteria.findAllByOrderBySortOrderAsc().stream().map(CriterionDto::of).toList());
    }

    // ---------- UC-04 ----------

    @Transactional
    public Saved submitReview(User user, String slug, UUID editId, ReviewRequest req) {
        Company company = activeCompany(slug);
        List<Criterion> list = criteria.findAllByOrderBySortOrderAsc();
        Map<String, Integer> given = req.ratings() == null ? Map.of() : req.ratings();
        List<String> missing = list.stream().filter(c -> {
            Integer v = given.get(c.getKey());
            return v == null || v < 1 || v > 5;
        }).map(Criterion::getName).toList();
        if (!missing.isEmpty()) throw ApiException.bad("Дараах шалгуурт од өгнө үү: " + String.join(", ", missing) + ".", "ratings");

        String jobTitle = trim(req.jobTitle()), pros = trim(req.pros()), cons = trim(req.cons());
        boolean anonymous = req.anonymous() == null || req.anonymous();
        if (jobTitle.length() < 2 || jobTitle.length() > 80) throw ApiException.bad("Албан тушаалаа оруулна уу.", "jobTitle");
        if (req.employmentStatus() == null) throw ApiException.bad("Ажлын байдлаа сонгоно уу.", "employmentStatus");
        if (pros.length() < 10 || cons.length() < 10) throw ApiException.bad("Давуу болон сул талыг дор хаяж 10 тэмдэгтээр бичнэ үү.", "pros", "cons");
        if (pros.length() > 3000 || cons.length() > 3000) throw ApiException.bad("Бичвэр 3000 тэмдэгтээс хэтрэхгүй байх ёстой.");

        String authorName = displayNameFor(user, anonymous, req.displayName());
        String key = crypto.authorKey(user.getId(), company.getId());
        ContentFilter.Result check = ContentFilter.checkAll(List.of(jobTitle, pros, cons), bannedWords());

        Review review;
        if (editId != null) {
            review = reviews.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN)
                    .orElseThrow(() -> ApiException.notFound("Засах үнэлгээ олдсонгүй."));
            review.getRatings().clear();
            reviews.saveAndFlush(review);
        } else {
            reviews.archiveOpen(company.getId(), key, OPEN, since());
            review = new Review();
            review.setCompany(company);
            review.setAuthorKey(key);
        }
        review.setJobTitle(jobTitle);
        review.setEmploymentStatus(req.employmentStatus());
        review.setPros(pros);
        review.setCons(cons);
        review.setAnonymous(anonymous);
        review.setAuthorName(authorName);
        review.setStatus(check.ok() ? ContentStatus.PUBLISHED : ContentStatus.DISPUTED);
        review.setFlagReason(check.ok() ? null : check.describe());
        for (Criterion c : list) review.getRatings().add(new ReviewRating(review, c, given.get(c.getKey())));
        review = reviews.saveAndFlush(review);
        scores.recalc(company.getId());
        return new Saved(review.getId(), review.getStatus(), filterMessage(check.ok(), "Үнэлгээ нийтлэгдлээ. Баярлалаа!"));
    }

    // ---------- UC-05 ----------

    @Transactional
    public Saved submitSalary(User user, String slug, UUID editId, SalaryRequest req) {
        Company company = activeCompany(slug);
        String extra = Catalog.blankToNull(req.extraDuties());
        if (!Catalog.JOB_CATEGORIES.contains(trim(req.jobCategory()))) throw ApiException.bad("Албан тушаалын ангиллаа сонгоно уу.", "jobCategory");
        if (!Catalog.EXPERIENCE_RANGES.contains(trim(req.experience()))) throw ApiException.bad("Ажлын туршлагаа сонгоно уу.", "experience");
        if (req.monthlySalary() == null || req.monthlySalary() < 100_000 || req.monthlySalary() > Catalog.MAX_SALARY)
            throw ApiException.bad("Сарын цалин бодит бус байна. 100 000₮-өөс 100 000 000₮-ийн хооронд оруулна уу.", "monthlySalary");
        if (req.contractType() == null) throw ApiException.bad("Гэрээний төрлөө сонгоно уу.", "contractType");
        checkMonths(req.contractMonths(), "Гэрээний хугацаа");
        checkMonths(req.probationMonths(), "Туршилтын хугацаа");
        if (extra != null && extra.length() > 500) throw ApiException.bad("Нэмэлт үүргийн тайлбар 500 тэмдэгтээс хэтрэхгүй.");

        String key = crypto.authorKey(user.getId(), company.getId());
        ContentFilter.Result check = ContentFilter.checkAll(Arrays.asList(extra), bannedWords());
        SalaryReport s;
        if (editId != null) {
            s = salaries.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN).orElseThrow(() -> ApiException.notFound("Засах мэдээлэл олдсонгүй."));
        } else {
            salaries.archiveOpen(company.getId(), key, OPEN, since());
            s = new SalaryReport();
            s.setCompany(company);
            s.setAuthorKey(key);
        }
        s.setJobCategory(trim(req.jobCategory()));
        s.setExperience(trim(req.experience()));
        s.setMonthlySalary(req.monthlySalary().intValue());
        s.setContractType(req.contractType());
        s.setContractMonths(req.contractMonths());
        s.setProbationMonths(req.probationMonths());
        s.setHasPenaltyClause(Boolean.TRUE.equals(req.hasPenaltyClause()));
        s.setExtraDuties(extra);
        s.setStatus(check.ok() ? ContentStatus.PUBLISHED : ContentStatus.DISPUTED);
        s.setFlagReason(check.ok() ? null : "Автомат шүүлтүүр: " + String.join(", ", check.reasons()));
        s = salaries.save(s);
        return new Saved(s.getId(), s.getStatus(), check.ok() ? "Мэдээлэл хадгалагдлаа. Баярлалаа!" : "Админ шалгасны дараа нийтлэгдэнэ.");
    }

    private static void checkMonths(Integer v, String name) {
        if (v != null && (v < 0 || v > 120)) throw ApiException.bad(name + " 0–120 сарын хооронд байна.");
    }

    // ---------- UC-06 ----------

    @Transactional
    public Saved submitInterview(User user, String slug, UUID editId, InterviewRequest req) {
        Company company = activeCompany(slug);
        String position = trim(req.position()), stages = trim(req.stages()), questions = trim(req.questions());
        boolean anonymous = req.anonymous() == null || req.anonymous();
        if (position.length() < 2 || position.length() > 80) throw ApiException.bad("Албан тушаалаа оруулна уу.", "position");
        if (stages.length() < 3 || stages.length() > 1000) throw ApiException.bad("Ярилцлагын шатуудыг бичнэ үү.", "stages");
        if (questions.length() < 5 || questions.length() > 3000) throw ApiException.bad("Асуусан асуултуудаас бичнэ үү.", "questions");
        if (req.difficulty() == null || req.difficulty() < 1 || req.difficulty() > 5) throw ApiException.bad("Хүндийн зэргээ сонгоно уу.", "difficulty");
        if (req.result() == null) throw ApiException.bad("Үр дүнгээ сонгоно уу.", "result");

        String authorName = displayNameFor(user, anonymous, req.displayName());
        String key = crypto.authorKey(user.getId(), company.getId());
        ContentFilter.Result check = ContentFilter.checkAll(List.of(position, stages, questions), bannedWords());
        InterviewExperience i;
        if (editId != null) {
            i = interviews.findByIdAndAuthorKeyAndStatusIn(editId, key, OPEN).orElseThrow(() -> ApiException.notFound("Засах мэдээлэл олдсонгүй."));
        } else {
            interviews.archiveOpen(company.getId(), key, OPEN, since());
            i = new InterviewExperience();
            i.setCompany(company);
            i.setAuthorKey(key);
        }
        i.setPosition(position);
        i.setStages(stages);
        i.setQuestions(questions);
        i.setDifficulty(req.difficulty());
        i.setResult(req.result());
        i.setAnonymous(anonymous);
        i.setAuthorName(authorName);
        i.setStatus(check.ok() ? ContentStatus.PUBLISHED : ContentStatus.DISPUTED);
        i.setFlagReason(check.ok() ? null : check.describe());
        i = interviews.save(i);
        return new Saved(i.getId(), i.getStatus(), filterMessage(check.ok(), "Мэдээлэл нийтлэгдлээ. Баярлалаа!"));
    }
}
