package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.domain.Role;
import mn.review.api.domain.User;
import mn.review.api.service.AdminService;
import mn.review.api.service.AdminService.*;
import mn.review.api.service.CurrentUserService;
import mn.review.api.web.dto.Dtos.CompanyDto;
import mn.review.api.web.dto.Dtos.Message;
import mn.review.api.web.dto.Dtos.UserDto;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Админы хяналтын самбарын REST endpoint-ууд. Бүгд ADMIN эрх шаардана. */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Админ")
public class AdminController {
    private final AdminService service;
    private final CurrentUserService current;

    public AdminController(AdminService service, CurrentUserService current) {
        this.service = service;
        this.current = current;
    }

    private User admin() {
        return current.require(Role.ADMIN);
    }

    @GetMapping("/counts")
    public Counts counts() {
        admin();
        return service.counts();
    }

    // UC-12
    @GetMapping("/requests")
    public Requests requests() {
        admin();
        return service.requests();
    }

    @GetMapping("/requests/{id}/files/{which}")
    @Operation(summary = "Хүсэлтийн хавсралт (which = registry | auth)")
    public ResponseEntity<FileSystemResource> file(@PathVariable UUID id, @PathVariable String which) throws Exception {
        admin();
        Path p = service.requestFile(id, which);
        if (!Files.exists(p)) return ResponseEntity.notFound().build();
        String type = Files.probeContentType(p);
        return ResponseEntity.ok()
                .contentType(type == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(type))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(new FileSystemResource(p));
    }

    public record DecisionBody(String decision, String reason) {
    }

    @PostMapping("/requests/{id}/decision")
    @Operation(summary = "UC-12 Хүсэлтийг зөвшөөрөх (approve) эсвэл татгалзах (reject)")
    public Message decide(@PathVariable UUID id, @RequestBody DecisionBody body) {
        admin();
        return new Message(service.decide(id, "approve".equals(body.decision()), body.reason()));
    }

    // UC-13
    @GetMapping("/moderation")
    public Queue queue() {
        admin();
        return service.queue();
    }

    public record ModerateBody(String decision) {
    }

    @PostMapping("/moderation/{kind}/{id}")
    @Operation(summary = "UC-13 Маргаантай мэдээлэл: publish | invalid | block")
    public Message moderate(@PathVariable String kind, @PathVariable UUID id, @RequestBody ModerateBody body) {
        admin();
        return new Message(service.moderate(kind, id, body.decision()));
    }

    // UC-16
    @GetMapping("/users")
    public Users users() {
        admin();
        return service.users();
    }

    @GetMapping("/users/{id}")
    public UserDto user(@PathVariable UUID id) {
        admin();
        return service.user(id);
    }

    @GetMapping("/users/by-phone")
    public UserDto byPhone(@RequestParam String phone) {
        admin();
        return service.findByPhone(phone);
    }

    public record BlockBody(boolean blocked) {
    }

    @PostMapping("/users/{id}/block")
    @Operation(summary = "UC-16 Хэрэглэгчийн эрх хаах, сэргээх")
    public UserDto block(@PathVariable UUID id, @RequestBody BlockBody body) {
        return service.setBlocked(admin(), id, body.blocked());
    }

    @PostMapping("/users/{id}/revoke-rep")
    public UserDto revoke(@PathVariable UUID id) {
        admin();
        return service.revokeRep(id);
    }

    // UC-14
    public record MatrixBody(double[][] matrix) {
    }

    @PutMapping("/criteria")
    @Operation(summary = "UC-14 AHP хос харьцуулалтын матрицаар жин шинэчлэх")
    public CriteriaSaved criteria(@RequestBody MatrixBody body) {
        admin();
        return service.saveCriteria(body.matrix());
    }

    // Байгууллага
    @GetMapping("/companies")
    public List<CompanyDto> companies() {
        admin();
        return service.companies();
    }

    @PostMapping("/companies")
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyDto addCompany(@RequestBody NewCompany body) {
        admin();
        return service.addCompany(body);
    }

    @PostMapping("/companies/{id}/toggle-active")
    public CompanyDto toggle(@PathVariable UUID id) {
        admin();
        return service.toggleActive(id);
    }

    // Хориотой үг
    @GetMapping("/words")
    public List<Word> words() {
        admin();
        return service.words();
    }

    public record WordBody(String word) {
    }

    @PostMapping("/words")
    public Word addWord(@RequestBody WordBody body) {
        admin();
        return service.addWord(body.word());
    }

    @DeleteMapping("/words/{id}")
    public ResponseEntity<Void> removeWord(@PathVariable UUID id) {
        admin();
        service.removeWord(id);
        return ResponseEntity.noContent().build();
    }
}
