package mn.review.api.service;

import mn.review.api.common.Catalog;
import mn.review.api.config.AppProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Нэрээ нууцлалт ба нэг удаагийн кодын токены нэгжийн тест (24--28). */
class CryptoServiceTest {
    final CryptoService crypto = new CryptoService(
            new AppProperties("test-hmac-secret-0123456789", "x".repeat(32), 30, List.of(), "mock", null, null, "storage", "", List.of(), false),
            JsonMapper.builder().build());

    @Test
    @DisplayName("24. Утасны дугаарыг +976 угтваргүй 8 оронтой хэлбэрт оруулна")
    void normalizePhone() {
        assertEquals("99112233", CryptoService.normalizePhone("+976 9911-2233"));
        assertEquals("88112233", CryptoService.normalizePhone("88112233"));
        assertNull(CryptoService.normalizePhone("12345678"));
        assertNull(CryptoService.normalizePhone("9911223"));
    }

    @Test
    @DisplayName("25. author_key нь хэрэглэгч ба байгууллага бүрт өөр, тогтмол")
    void authorKeyIsStablePerPair() {
        UUID u = UUID.randomUUID(), c1 = UUID.randomUUID(), c2 = UUID.randomUUID();
        assertEquals(crypto.authorKey(u, c1), crypto.authorKey(u, c1));
        assertNotEquals(crypto.authorKey(u, c1), crypto.authorKey(u, c2));
        assertFalse(crypto.phoneHash("99112233").contains("99112233"));
    }

    @Test
    @DisplayName("26. Гарын үсэгтэй токен зөв уншигдана")
    void tokenRoundTrip() {
        String t = crypto.signToken(Map.of("p", "abc", "purpose", "login"), 60);
        assertEquals("abc", crypto.verifyToken(t).get("p"));
    }

    @Test
    @DisplayName("27. Өөрчилсөн эсвэл хугацаа нь дууссан токеныг хүлээн авахгүй")
    void tamperedOrExpiredTokenRejected() {
        String t = crypto.signToken(Map.of("p", "abc"), 60);
        String forged = t.substring(0, t.indexOf('.') - 2) + "xx" + t.substring(t.indexOf('.'));
        assertNull(crypto.verifyToken(forged));
        assertNull(crypto.verifyToken(crypto.signToken(Map.of("p", "abc"), -1)));
    }

    @Test
    @DisplayName("28. Байгууллагын нэрээс латин slug үүсгэнэ")
    void slugify() {
        assertEquals("tenger-soft", Catalog.slugify("Тэнгэр Софт ХХК"));
        assertEquals("khukh-tolgoi-finans", Catalog.slugify("Хөх Толгой Финанс ХХК"));
    }
}
