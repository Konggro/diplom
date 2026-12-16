package mn.review.api.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mn.review.api.common.Catalog;
import mn.review.api.service.CompanyService;
import mn.review.api.service.ScoreService;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Нэвтрэлт шаардахгүй унших хүсэлтүүд: хайлт, дэлгэрэнгүй, харьцуулалт, шалгуур. */
@RestController
@RequestMapping("/api")
@Tag(name = "Нийтийн мэдээлэл")
public class PublicController {
    private final CompanyService companies;
    private final ScoreService scores;

    public PublicController(CompanyService companies, ScoreService scores) {
        this.companies = companies;
        this.scores = scores;
    }

    @GetMapping("/meta")
    @Operation(summary = "Сонголтын жагсаалтууд")
    public Map<String, Object> meta() {
        return Map.of("industries", Catalog.INDUSTRIES, "locations", Catalog.LOCATIONS, "companySizes", Catalog.COMPANY_SIZES,
                "jobCategories", Catalog.JOB_CATEGORIES, "experienceRanges", Catalog.EXPERIENCE_RANGES,
                "minCountToShow", ScoreService.MIN_COUNT_TO_SHOW, "maxSalary", Catalog.MAX_SALARY);
    }

    @GetMapping("/criteria")
    @Operation(summary = "Шалгуур ба AHP жин")
    public List<CriterionDto> criteria() {
        return scores.criteria().stream().map(CriterionDto::of).toList();
    }

    @GetMapping("/companies/home")
    @Operation(summary = "Нүүр хуудасны мэдээлэл")
    public CompanyService.Home home() {
        return companies.home();
    }

    @GetMapping("/companies")
    @Operation(summary = "UC-01 Байгууллага хайх, шүүх")
    public List<CompanyDto> search(@RequestParam(required = false) String q, @RequestParam(required = false) String industry,
                                   @RequestParam(required = false) String location, @RequestParam(required = false) Double minScore,
                                   @RequestParam(required = false) String sort, @RequestParam(required = false) Integer limit) {
        return companies.search(new CompanyService.SearchFilters(q, industry, location, minScore, sort, limit));
    }

    @GetMapping("/companies/compare")
    @Operation(summary = "2–4 байгууллагыг харьцуулах (slugs=a,b,c)")
    public List<CompanyService.CompareItem> compare(@RequestParam String slugs) {
        return companies.compare(Arrays.stream(slugs.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
    }

    @GetMapping("/companies/{slug}")
    @Operation(summary = "UC-03 Байгууллагын дэлгэрэнгүй, шалгуур тус бүрийн оноо")
    public CompanyService.Detail detail(@PathVariable String slug) {
        return companies.detail(slug);
    }

    @GetMapping("/companies/{slug}/reviews")
    public Page<ReviewDto> reviews(@PathVariable String slug, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return companies.reviews(slug, page, size);
    }

    @GetMapping("/companies/{slug}/salaries")
    public CompanyService.Salaries salaries(@PathVariable String slug) {
        return companies.salaries(slug);
    }

    @GetMapping("/companies/{slug}/interviews")
    public List<InterviewDto> interviews(@PathVariable String slug) {
        return companies.interviews(slug);
    }
}
