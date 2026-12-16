package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.service.AccountService;
import mn.review.api.service.CurrentUserService;
import mn.review.api.web.dto.Dtos.UserDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Нэвтэрсэн хэрэглэгчийн өөрийн бүртгэл ба оруулсан мэдээлэл. */
@RestController
@RequestMapping("/api/me")
@Tag(name = "Миний бүртгэл")
public class MeController {
    private final AccountService account;
    private final CurrentUserService current;

    public MeController(AccountService account, CurrentUserService current) {
        this.account = account;
        this.current = current;
    }

    @GetMapping
    @Operation(summary = "Хэрэглэгчийн мэдээлэл ба оруулсан мэдээллийн жагсаалт")
    public AccountService.Me me() {
        return account.me(current.requireSignedIn());
    }

    @GetMapping("/user")
    @Operation(summary = "Зөвхөн хэрэглэгчийн мэдээлэл (толгой хэсэгт)")
    public UserDto user() {
        return UserDto.of(current.requireSignedIn());
    }

    public record NameBody(String displayName) {
    }

    @PatchMapping
    public UserDto updateName(@RequestBody NameBody body) {
        return account.updateDisplayName(current.require(), body.displayName());
    }

    @DeleteMapping("/entries/{kind}/{id}")
    @Operation(summary = "UC-07 Өөрийн мэдээллийг устгах")
    public ResponseEntity<Void> deleteEntry(@PathVariable String kind, @PathVariable UUID id) {
        account.deleteEntry(current.require(), kind, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/entries/{kind}/{id}/anonymity")
    @Operation(summary = "UC-07 Нэрээ нууцлах эсэхийг сэлгэх")
    public Map<String, Boolean> toggle(@PathVariable String kind, @PathVariable UUID id) {
        return Map.of("isAnonymous", account.toggleAnonymity(current.require(), kind, id));
    }

    public record PhoneBody(String phone) {
    }

    public record ConfirmBody(String code, String token) {
    }

    @PostMapping("/delete/code")
    @Operation(summary = "UC-08 Бүртгэл устгах: SMS код авах")
    public AccountService.DeleteCode deleteCode(@RequestBody PhoneBody body) {
        return account.requestDeleteCode(current.requireSignedIn(), body.phone());
    }

    @PostMapping("/delete/confirm")
    @Operation(summary = "UC-08 Бүртгэл устгах: кодоор баталгаажуулах")
    public ResponseEntity<Void> deleteConfirm(@RequestBody ConfirmBody body) {
        account.deleteAccount(current.requireSignedIn(), body.code(), body.token());
        return ResponseEntity.noContent().build();
    }
}
