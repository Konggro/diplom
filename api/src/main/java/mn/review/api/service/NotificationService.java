package mn.review.api.service;

import mn.review.api.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** SMS болон и-мэйл илгээх. app.sms-provider=mock үед кодыг лог руу хэвлэнэ (хөгжүүлэлтэд). */
@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final AppProperties props;
    private final RestClient http = RestClient.create();

    public NotificationService(AppProperties props) {
        this.props = props;
    }

    public void sendSms(String phone, String text) {
        if (props.mockSms()) {
            log.info("[SMS mock] {}: {}", phone, text);
            return;
        }
        http.post().uri(props.smsHttpUrl())
                .header("Authorization", "Bearer " + props.smsHttpToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("to", phone, "text", text))
                .retrieve().toBodilessEntity();
    }

    public void sendEmail(String to, String subject, String text) {
        log.info("[Email mock] {}: {}\n{}", to, subject, text);
    }

    public boolean isMock() {
        return props.mockSms();
    }
}
