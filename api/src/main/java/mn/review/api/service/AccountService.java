package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.domain.*;
import mn.review.api.repository.*;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;

/** UC-07 Өөрийн мэдээллийг удирдах, UC-08 Бүртгэл устгах. */
@Service
public class AccountService {
    private final CompanyRepository companies;
    private final ReviewRepository reviews;
    private final SalaryReportRepository salaries;
    private final InterviewRepository interviews;
    private final UserRepository users;
    private final CryptoService crypto;
    private final RateLimiter limiter;
    private final NotificationService notify;
    private final ScoreService scores;

    public AccountService(CompanyRepository companies, ReviewRepository reviews, SalaryReportRepository salaries,
                          InterviewRepository interviews, UserRepository users, CryptoService crypto, RateLimiter limiter,
                          NotificationService notify, ScoreService scores) {
        this.companies = companies;
        this.reviews = reviews;
        this.salaries = salaries;
        this.interviews = interviews;
        this.users = users;
        this.crypto = crypto;
        this.limiter = limiter;
        this.notify = notify;
        this.scores = scores;
    }

    public record CompanyRef(String name, String slug) {
    }

    public record MyEntry<T>(CompanyRef company, T entry) {
    }

    public record Me(UserDto user, List<MyEntry<ReviewDto>> reviews, List<MyEntry<SalaryDto>> salaries,
                     List<MyEntry<InterviewDto>> interviews) {
    }

    /** Хэрэглэгчийн бүх author_key-ийг байгууллага бүрээр тооцно (өгөгдлийн санд шууд холбоос байхгүй). */
    private Map<String, Company> keysOf(User user) {
        Map<String, Company> m = new HashMap<>();
        for (Company c : companies.findAll()) m.put(crypto.authorKey(user.getId(), c.getId()), c);
        return m;
    }

    @Transactional(readOnly = true)
    public Me me(User user) {
        Map<String, Company> keys = keysOf(user);
        Function<Company, CompanyRef> ref = c -> new CompanyRef(c.getName(), c.getSlug());
        return new Me(UserDto.of(user),
                reviews.findByAuthorKeyInOrderByCreatedAtDesc(keys.keySet()).stream().filter(r -> r.getStatus() != ContentStatus.ARCHIVED)
                        .map(r -> new MyEntry<>(ref.apply(r.getCompany()), ReviewDto.of(r, false))).toList(),
                salaries.findByAuthorKeyInOrderByCreatedAtDesc(keys.keySet()).stream().filter(s -> s.getStatus() != ContentStatus.ARCHIVED)
                        .map(s -> new MyEntry<>(ref.apply(s.getCompany()), SalaryDto.of(s))).toList(),
                interviews.findByAuthorKeyInOrderByCreatedAtDesc(keys.keySet()).stream().filter(i -> i.getStatus() != ContentStatus.ARCHIVED)
                        .map(i -> new MyEntry<>(ref.apply(i.getCompany()), InterviewDto.of(i))).toList());
    }

    @Transactional
    public UserDto updateDisplayName(User user, String raw) {
        String name = raw == null ? "" : raw.trim();
        if (!name.isEmpty() && (name.length() < 2 || name.length() > 40)) throw ApiException.bad("Нэр 2–40 тэмдэгттэй байна.", "displayName");
        user.setDisplayName(name.isEmpty() ? null : name);
        return UserDto.of(users.save(user));
    }

    /** Өөрийн мэдээлэл мөн эсэхийг author_key-ээр шалгана. */
    private void assertOwn(User user, Company company, String authorKey) {
        if (!authorKey.equals(crypto.authorKey(user.getId(), company.getId()))) throw ApiException.notFound("Мэдээлэл олдсонгүй.");
    }

    @Transactional
    public void deleteEntry(User user, String kind, UUID id) {
        switch (kind) {
            case "review" -> {
                Review r = reviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                assertOwn(user, r.getCompany(), r.getAuthorKey());
                UUID companyId = r.getCompany().getId();
                reviews.delete(r);
                reviews.flush();
                scores.recalc(companyId);
            }
            case "salary" -> {
                SalaryReport s = salaries.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                assertOwn(user, s.getCompany(), s.getAuthorKey());
                salaries.delete(s);
            }
            case "interview" -> {
                InterviewExperience i = interviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                assertOwn(user, i.getCompany(), i.getAuthorKey());
                interviews.delete(i);
            }
            default -> throw ApiException.bad("Төрөл буруу.");
        }
    }

    /** UC-07 3б: нэрээ нууцлах эсэхийг өөрчлөх. Цалингийн мэдээлэл үргэлж нэрээ нууцалсан. */
    @Transactional
    public boolean toggleAnonymity(User user, String kind, UUID id) {
        switch (kind) {
            case "review" -> {
                Review r = reviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                assertOwn(user, r.getCompany(), r.getAuthorKey());
                boolean anon = !r.isAnonymous();
                if (!anon && user.getDisplayName() == null) throw ApiException.bad("Эхлээд харагдах нэрээ оруулна уу.", "displayName");
                r.setAnonymous(anon);
                r.setAuthorName(anon ? null : user.getDisplayName());
                return anon;
            }
            case "interview" -> {
                InterviewExperience i = interviews.findById(id).orElseThrow(() -> ApiException.notFound("Мэдээлэл олдсонгүй."));
                assertOwn(user, i.getCompany(), i.getAuthorKey());
                boolean anon = !i.isAnonymous();
                if (!anon && user.getDisplayName() == null) throw ApiException.bad("Эхлээд харагдах нэрээ оруулна уу.", "displayName");
                i.setAnonymous(anon);
                i.setAuthorName(anon ? null : user.getDisplayName());
                return anon;
            }
            default -> throw ApiException.bad("Цалингийн мэдээлэл үргэлж нэрээ нууцалсан байна.");
        }
    }

    public record DeleteCode(String token, String devCode) {
    }

    /** UC-08 1-р алхам: бүртгэлийн утасны дугаарыг дахин оруулж SMS код авна. */
    public DeleteCode requestDeleteCode(User user, String rawPhone) {
        String phone = CryptoService.normalizePhone(rawPhone);
        if (phone == null || !crypto.phoneHash(phone).equals(user.getPhoneHash()))
            throw ApiException.bad("Энэ бүртгэлийн утасны дугаарыг оруулна уу.", "phone");
        if (!limiter.allow("sms:" + user.getPhoneHash(), AuthService.SMS_PER_HOUR, 3_600_000))
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Хэт олон удаа код хүссэн байна. Дараа дахин оролдоно уу.");
        String code = crypto.randomCode();
        notify.sendSms(phone, "Бүртгэл устгах код: " + code + ". Бусдад бүү хэлээрэй.");
        String token = crypto.signToken(Map.of("u", user.getId().toString(), "c", crypto.codeHash(user.getId().toString(), code), "purpose", "delete"), AuthService.CODE_TTL_SECONDS);
        return new DeleteCode(token, notify.isMock() ? code : null);
    }

    /**
     * UC-08 2-р алхам: кодыг шалгаад бүртгэлийг устгана. Нэрээ нууцалсан мэдээлэл статистикт үлдэх бөгөөд
     * author_key-ээр хэнийх болохыг тогтоох боломжгүй болно. Нэрээ харуулсан мэдээллийг нэрээ нууцалсан болгоно.
     */
    @Transactional
    public void deleteAccount(User user, String rawCode, String token) {
        String code = rawCode == null ? "" : rawCode.trim();
        String uid = user.getId().toString();
        Map<String, Object> data = crypto.verifyToken(token);
        if (data == null || !"delete".equals(data.get("purpose")) || !uid.equals(data.get("u"))
                || !Objects.equals(data.get("c"), crypto.codeHash(uid, code)) || !limiter.consumeOnce(token, 600_000))
            throw ApiException.bad("Код буруу эсвэл хугацаа нь дууссан байна.", "code");
        Set<String> keys = keysOf(user).keySet();
        reviews.anonymize(keys);
        interviews.anonymize(keys);
        users.delete(user);
    }
}
