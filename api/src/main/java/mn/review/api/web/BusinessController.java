package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.domain.Role;
import mn.review.api.service.BusinessService;
import mn.review.api.service.BusinessService.*;
import mn.review.api.service.CurrentUserService;
import mn.review.api.web.dto.Dtos.CompanyDto;
import mn.review.api.web.dto.Dtos.ResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/** Байгууллагын төлөөлөгчийн үйлдлүүд. */
@RestController
@RequestMapping("/api/business")
@Tag(name = "Байгууллагын төлөөлөгч")
public class BusinessController {
    private final BusinessService service;
    private final CurrentUserService current;

    public BusinessController(BusinessService service, CurrentUserService current) {
        this.service = service;
        this.current = current;
    }

    @GetMapping("/lookup")
    @Operation(summary = "UC-09 Бүртгүүлэх байгууллагаа нэр эсвэл регистрийн дугаараар хайх")
    public List<CompanyDto> lookup(@RequestParam String q) {
        current.require();
        return service.lookup(q);
    }

    @GetMapping("/lookup/{id}")
    public CompanyDto lookupOne(@PathVariable UUID id) {
        current.require();
        return service.lookupOne(id);
    }

    @PostMapping(path = "/requests", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "UC-09 Байгууллага бүртгүүлэх хүсэлт (баримт хавсаргана)")
    public EmailCode register(@ModelAttribute RegisterForm form, @RequestPart(name = "registryDoc", required = false) MultipartFile registryDoc,
                              @RequestPart(name = "authDoc", required = false) MultipartFile authDoc) {
        return service.register(current.require(), form, registryDoc, authDoc);
    }

    public record VerifyBody(String code, String token) {
    }

    @PostMapping("/requests/{id}/verify")
    @Operation(summary = "UC-09 Албан ёсны и-мэйлийг кодоор баталгаажуулах")
    public RequestDto verify(@PathVariable UUID id, @RequestBody VerifyBody body) {
        return service.verifyEmail(current.require(), id, body.code(), body.token());
    }

    @GetMapping("/requests")
    public List<RequestDto> myRequests() {
        return service.myRequests(current.require());
    }

    @GetMapping
    @Operation(summary = "Төлөөлөгчийн самбар")
    public Dashboard dashboard(@RequestParam(defaultValue = "false") boolean unanswered) {
        return service.dashboard(current.require(Role.COMPANY_REP), unanswered);
    }

    @PutMapping(path = "/company", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "UC-10 Байгууллагын мэдээлэл засах")
    public CompanyDto update(@RequestParam(required = false) String description, @RequestParam(required = false) String website,
                             @RequestPart(name = "logo", required = false) MultipartFile logo) {
        return service.updateInfo(current.require(Role.COMPANY_REP), description, website, logo);
    }

    public record ResponseBody(String body) {
    }

    @PutMapping("/reviews/{reviewId}/response")
    @Operation(summary = "UC-11 Үнэлгээнд хариу бичих, засах")
    public ResponseDto respond(@PathVariable UUID reviewId, @RequestBody ResponseBody body) {
        return service.saveResponse(current.require(Role.COMPANY_REP), reviewId, body.body());
    }

    @DeleteMapping("/reviews/{reviewId}/response")
    public ResponseEntity<Void> deleteResponse(@PathVariable UUID reviewId) {
        service.deleteResponse(current.require(Role.COMPANY_REP), reviewId);
        return ResponseEntity.noContent().build();
    }
}
