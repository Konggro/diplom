package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.config.AppProperties;
import mn.review.api.domain.Role;
import mn.review.api.domain.User;
import mn.review.api.repository.UserRepository;
import mn.review.api.web.dto.Dtos.UserDto;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** UC-02 Нэвтрэх: утасны дугаар + SMS-ээр ирсэн нэг удаагийн кодоор баталгаажуулж JWT олгоно. */
@Service
public class AuthService {
    public static final long CODE_TTL_SECONDS = 5 * 60;
    public static final int SMS_PER_HOUR = 5;

    private final CryptoService crypto;
    private final RateLimiter limiter;
    private final NotificationService notify;
    private final UserRepository users;
    private final JwtEncoder jwt;
    private final AppProperties props;

    public AuthService(CryptoService crypto, RateLimiter limiter, NotificationService notify, UserRepository users, JwtEncoder jwt, AppProperties props) {
        this.crypto = crypto;
        this.limiter = limiter;
        this.notify = notify;
        this.users = users;
        this.jwt = jwt;
        this.props = props;
    }

    public record CodeSent(String phone, String token, String devCode) {
    }

    public record SignedIn(String accessToken, Instant expiresAt, UserDto user) {
    }

    /** 1-р алхам: SMS код илгээх. Код 5 минут хүчинтэй, нэг дугаарт цагт 5 удаа. */
    public CodeSent requestCode(String rawPhone) {
        String phone = CryptoService.normalizePhone(rawPhone);
        if (phone == null) throw ApiException.bad("Утасны дугаараа 8 оронтойгоор зөв оруулна уу.", "phone");
        String hash = crypto.phoneHash(phone);
        if (!limiter.allow("sms:" + hash, SMS_PER_HOUR, 3_600_000))
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Хэт олон удаа код хүссэн байна. 1 цагийн дараа дахин оролдоно уу.");
        String code = crypto.randomCode();
        try {
            notify.sendSms(phone, "Таны нэвтрэх код: " + code + ". 5 минут хүчинтэй.");
        } catch (RuntimeException e) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_GATEWAY, "SMS илгээж чадсангүй. Түр хүлээгээд дахин оролдоно уу.");
        }
        String token = crypto.signToken(Map.of("p", hash, "c", crypto.codeHash(hash, code), "purpose", "login"), CODE_TTL_SECONDS);
        return new CodeSent(phone, token, notify.isMock() ? code : null);
    }

    /** 2-р алхам: кодыг шалгаж, хэрэглэгчийг (шинэ бол) үүсгээд JWT буцаана. */
    @Transactional
    public SignedIn verify(String rawPhone, String rawCode, String token) {
        String phone = CryptoService.normalizePhone(rawPhone);
        String code = rawCode == null ? "" : rawCode.trim();
        ApiException invalid = ApiException.bad("Код буруу эсвэл хугацаа нь дууссан байна.", "code");
        if (phone == null || !code.matches("\\d{6}")) throw invalid;
        String hash = crypto.phoneHash(phone);
        Map<String, Object> data = crypto.verifyToken(token);
        if (data == null || !"login".equals(data.get("purpose")) || !hash.equals(data.get("p"))
                || !Objects.equals(data.get("c"), crypto.codeHash(hash, code))) throw invalid;
        if (!limiter.consumeOnce(token, 600_000)) throw invalid;

        boolean isAdmin = props.adminPhones() != null && props.adminPhones().stream()
                .map(CryptoService::normalizePhone).anyMatch(phone::equals);
        User user = users.findByPhoneHash(hash).orElseGet(() -> {
            User u = new User();
            u.setPhoneHash(hash);
            u.setPhoneLast4(phone.substring(4));
            return users.save(u);
        });
        if (isAdmin) user.setRole(Role.ADMIN);
        return new SignedIn(issue(user), Instant.now().plus(Duration.ofDays(props.jwtTtlDays())), UserDto.of(user));
    }

    public String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("review-api")
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofDays(props.jwtTtlDays())))
                .claim("role", user.getRole().name())
                .build();
        return jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
