package mn.review.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Агуулгын шүүлтүүрийн нэгжийн тест (18--23). */
class ContentFilterTest {
    @Test
    @DisplayName("18. Энгийн бичвэрийг нэвтрүүлнэ")
    void plainTextPasses() {
        assertTrue(ContentFilter.check("Цалин цагтаа ордог, хамт олон сайн.", List.of("тэнэг")).ok());
    }

    @Test
    @DisplayName("19. Утасны дугаар илрүүлнэ")
    void detectsPhone() {
        assertTrue(ContentFilter.check("Над руу 99112233 залгаарай", List.of()).reasons().contains("Утасны дугаар"));
        assertFalse(ContentFilter.check("+976 8811-2233", List.of()).ok());
    }

    @Test
    @DisplayName("20. И-мэйл илрүүлнэ")
    void detectsEmail() {
        assertTrue(ContentFilter.check("bat@company.mn гэж бичээрэй", List.of()).reasons().contains("И-мэйл хаяг"));
    }

    @Test
    @DisplayName("21. Регистрийн дугаар илрүүлнэ")
    void detectsRegisterNumber() {
        assertTrue(ContentFilter.check("Менежер УБ90010112 гэдэг хүн", List.of()).reasons().contains("Регистрийн дугаар"));
    }

    @Test
    @DisplayName("22. Хориотой үгийг том жижиг үсгээс үл хамааран илрүүлнэ")
    void bannedWordCaseInsensitive() {
        assertTrue(ContentFilter.check("Дарга нь ТЭНЭГ хүн", List.of("тэнэг")).reasons().contains("Хориотой үг"));
    }

    @Test
    @DisplayName("23. Он, мөнгөн дүнг дугаар гэж андуурахгүй")
    void yearsAndAmountsPass() {
        assertTrue(ContentFilter.check("2022 оноос хойш 1500000 төгрөгийн цалинтай", List.of()).ok());
    }
}
