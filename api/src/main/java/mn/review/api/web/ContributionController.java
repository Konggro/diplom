package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.domain.User;
import mn.review.api.service.ContributionService;
import mn.review.api.service.ContributionService.*;
import mn.review.api.service.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Мэдээлэл оруулах, засах (нэвтэрсэн, эрх нь хаагдаагүй хэрэглэгч). */
@RestController
@RequestMapping("/api/companies/{slug}")
@Tag(name = "Мэдээлэл оруулах")
public class ContributionController {
    private final ContributionService service;
    private final CurrentUserService current;

    public ContributionController(ContributionService service, CurrentUserService current) {
        this.service = service;
        this.current = current;
    }

    @GetMapping("/contribution/{kind}")
    @Operation(summary = "Маягтын эхний төлөв (kind = review | salary | interview)")
    public Context context(@PathVariable String slug, @PathVariable String kind, @RequestParam(required = false) UUID edit) {
        return service.context(current.require(), slug, kind, edit);
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "UC-04 Байгууллагыг үнэлэх")
    public Saved createReview(@PathVariable String slug, @RequestBody ReviewRequest body) {
        return service.submitReview(current.require(), slug, null, body);
    }

    @PutMapping("/reviews/{id}")
    @Operation(summary = "UC-07 Үнэлгээ засах")
    public Saved updateReview(@PathVariable String slug, @PathVariable UUID id, @RequestBody ReviewRequest body) {
        return service.submitReview(current.require(), slug, id, body);
    }

    @PostMapping("/salaries")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "UC-05 Цалин, гэрээний нөхцөл оруулах")
    public Saved createSalary(@PathVariable String slug, @RequestBody SalaryRequest body) {
        return service.submitSalary(current.require(), slug, null, body);
    }

    @PutMapping("/salaries/{id}")
    public Saved updateSalary(@PathVariable String slug, @PathVariable UUID id, @RequestBody SalaryRequest body) {
        return service.submitSalary(current.require(), slug, id, body);
    }

    @PostMapping("/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "UC-06 Ярилцлагын туршлага оруулах")
    public Saved createInterview(@PathVariable String slug, @RequestBody InterviewRequest body) {
        return service.submitInterview(current.require(), slug, null, body);
    }

    @PutMapping("/interviews/{id}")
    public Saved updateInterview(@PathVariable String slug, @PathVariable UUID id, @RequestBody InterviewRequest body) {
        return service.submitInterview(current.require(), slug, id, body);
    }
}
