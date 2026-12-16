package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.service.AuthService;
import org.springframework.web.bind.annotation.*;

/** Нэвтрэлт: SMS код хүсэх, кодыг шалгаж JWT авах. */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Нэвтрэлт")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    public record PhoneBody(String phone) {
    }

    public record VerifyBody(String phone, String code, String token) {
    }

    @PostMapping("/code")
    @Operation(summary = "Утасны дугаар руу 6 оронтой код илгээх")
    public AuthService.CodeSent code(@RequestBody PhoneBody body) {
        return auth.requestCode(body.phone());
    }

    @PostMapping("/verify")
    @Operation(summary = "Кодыг шалгаж JWT олгох")
    public AuthService.SignedIn verify(@RequestBody VerifyBody body) {
        return auth.verify(body.phone(), body.code(), body.token());
    }
}
