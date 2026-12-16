package mn.review.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** application.properties доторх app.* тохиргоо. Нууц утгыг орчны хувьсагчаар дамжуулна. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String hmacSecret,
        String jwtSecret,
        long jwtTtlDays,
        List<String> adminPhones,
        String smsProvider,
        String smsHttpUrl,
        String smsHttpToken,
        String storageDir,
        String publicBaseUrl,
        List<String> corsOrigins,
        boolean seedDemo) {

    public boolean mockSms() {
        return smsProvider == null || smsProvider.isBlank() || smsProvider.equals("mock");
    }
}
