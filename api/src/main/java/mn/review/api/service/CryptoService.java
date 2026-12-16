package mn.review.api.service;

import mn.review.api.config.AppProperties;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * HMAC-д суурилсан нэрээ нууцлалтын функцууд: утасны дугаарын хэш, зохиогчийн түлхүүр,
 * нэг удаагийн кодын гарын үсэгтэй токен.
 */
@Service
public class CryptoService {
    private final byte[] secret;
    private final ObjectMapper json;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(AppProperties props, ObjectMapper json) {
        if (props.hmacSecret() == null || props.hmacSecret().length() < 16)
            throw new IllegalStateException("app.hmac-secret (HMAC_SECRET) тохируулаагүй байна");
        this.secret = props.hmacSecret().getBytes(StandardCharsets.UTF_8);
        this.json = json;
    }

    public String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Утасны дугаарыг +976 угтваргүй 8 оронтой хэлбэрт оруулна. Буруу бол null. */
    public static String normalizePhone(String input) {
        if (input == null) return null;
        String digits = input.replaceAll("\\D", "");
        if (digits.length() == 11 && digits.startsWith("976")) digits = digits.substring(3);
        return digits.matches("[6-9]\\d{7}") ? digits : null;
    }

    /** users.phone_hash: утасны дугаарыг ил хэлбэрээр хадгалахгүй. */
    public String phoneHash(String phone) {
        return hmac("phone:" + phone);
    }

    /** author_key = HMAC(user_id, company_id). */
    public String authorKey(UUID userId, UUID companyId) {
        return hmac("author:" + userId + ":" + companyId);
    }

    public String codeHash(String subject, String code) {
        return hmac("code:" + subject + ":" + code);
    }

    public String randomCode() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    /** Нэг удаагийн кодыг өгөгдлийн санд хадгалахгүйн тулд хугацаатай, гарын үсэгтэй токенд хийнэ. */
    public String signToken(Map<String, String> payload, long ttlSeconds) {
        Map<String, Object> body = new LinkedHashMap<>(payload);
        body.put("exp", System.currentTimeMillis() + ttlSeconds * 1000);
        String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.writeValueAsBytes(body));
        return b64 + "." + hmac("token:" + b64);
    }

    /** Гарын үсэг зөв, хугацаа дуусаагүй бол агуулгыг буцаана, эс бөгөөс null. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> verifyToken(String token) {
        if (token == null) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 2) return null;
        String expected = hmac("token:" + parts[0]);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), parts[1].getBytes(StandardCharsets.UTF_8))) return null;
        try {
            Map<String, Object> data = json.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
            long exp = ((Number) data.get("exp")).longValue();
            return exp > System.currentTimeMillis() ? data : null;
        } catch (Exception e) {
            return null;
        }
    }
}
