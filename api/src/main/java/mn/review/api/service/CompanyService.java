package mn.review.api.service;

import jakarta.persistence.criteria.Predicate;
import mn.review.api.common.ApiException;
import mn.review.api.domain.*;
import mn.review.api.repository.CompanyRepository;
import mn.review.api.repository.InterviewRepository;
import mn.review.api.repository.ReviewRepository;
import mn.review.api.repository.SalaryReportRepository;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** UC-01 Байгууллага хайх, UC-03 дэлгэрэнгүй үзэх, байгууллагуудыг харьцуулах. */
@Service
@Transactional(readOnly = true)
public class CompanyService {
    private final CompanyRepository companies;
    private final ReviewRepository reviews;
    private final SalaryReportRepository salaries;
    private final InterviewRepository interviews;
    private final ScoreService scores;

    public CompanyService(CompanyRepository companies, ReviewRepository reviews, SalaryReportRepository salaries, InterviewRepository interviews, ScoreService scores) {
        this.companies = companies;
        this.reviews = reviews;
        this.salaries = salaries;
        this.interviews = interviews;
        this.scores = scores;
    }

    public record SearchFilters(String q, String industry, String location, Double minScore, String sort, Integer limit) {
    }

    public List<CompanyDto> search(SearchFilters f) {
        Specification<Company> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isTrue(root.get("isActive")));
            if (f.industry() != null && !f.industry().isBlank()) p.add(cb.equal(root.get("industry"), f.industry()));
            if (f.location() != null && !f.location().isBlank()) p.add(cb.equal(root.get("location"), f.location()));
            if (f.minScore() != null && f.minScore() > 0) p.add(cb.ge(root.get("overallScore"), f.minScore()));
            return cb.and(p.toArray(Predicate[]::new));
        };
        Sort sort = switch (f.sort() == null ? "score" : f.sort()) {
            case "name" -> Sort.by("name");
            case "reviews" -> Sort.by(Sort.Order.desc("reviewCount"), Sort.Order.asc("name"));
            default -> Sort.by(Sort.Order.desc("overallScore").nullsLast(), Sort.Order.desc("reviewCount"));
        };
        int limit = f.limit() == null ? 50 : Math.min(Math.max(f.limit(), 1), 200);
        // Нэрээр хайлтыг Java талд хийнэ: PostgreSQL-ийн C locale дээр lower()/ILIKE кирилл үсгийг жижигрүүлдэггүй.
        String q = f.q() == null ? "" : f.q().trim().toLowerCase(Locale.ROOT);
        return companies.findAll(spec, sort).stream()
                .filter(c -> q.isEmpty() || c.getName().toLowerCase(Locale.ROOT).contains(q))
                .limit(limit).map(CompanyDto::of).toList();
    }

    public Company bySlug(String slug) {
        return companies.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Байгууллага олдсонгүй."));
    }

    public record Detail(CompanyDto company, Breakdown breakdown, long salaryCount, long interviewCount,
                         ContractSummary contract, List<ReviewDto> latestReviews) {
    }

    public Detail detail(String slug) {
        Company c = bySlug(slug);
        List<ReviewDto> latest = reviews.findByCompanyIdAndStatusOrderByCreatedAtDesc(c.getId(), ContentStatus.PUBLISHED)
                .stream().limit(3).map(r -> ReviewDto.of(r, true)).toList();
        return new Detail(CompanyDto.of(c), scores.breakdown(c.getId()),
                salaries.findByCompanyIdAndStatus(c.getId(), ContentStatus.PUBLISHED).size(),
                interviews.countByCompanyIdAndStatus(c.getId(), ContentStatus.PUBLISHED),
                scores.contractSummary(c.getId()), latest);
    }

    public Page<ReviewDto> reviews(String slug, int page, int size) {
        Company c = bySlug(slug);
        List<Review> all = reviews.findByCompanyIdAndStatusOrderByCreatedAtDesc(c.getId(), ContentStatus.PUBLISHED);
        int p = Math.max(page, 1), s = Math.min(Math.max(size, 1), 50);
        List<ReviewDto> items = all.stream().skip((long) (p - 1) * s).limit(s).map(r -> ReviewDto.of(r, true)).toList();
        return new Page<>(all.size(), p, s, items);
    }

    public record Salaries(List<SalaryStat> stats, List<ContractTypeShare> contractTypes, ContractSummary contract) {
    }

    public Salaries salaries(String slug) {
        Company c = bySlug(slug);
        return new Salaries(scores.salaryStats(c.getId()), scores.contractTypes(c.getId()), scores.contractSummary(c.getId()));
    }

    public List<InterviewDto> interviews(String slug) {
        Company c = bySlug(slug);
        return interviews.findByCompanyIdAndStatusOrderByCreatedAtDesc(c.getId(), ContentStatus.PUBLISHED)
                .stream().limit(50).map(InterviewDto::of).toList();
    }

    public record CompareItem(CompanyDto company, Breakdown breakdown, Integer medianSalary) {
    }

    /** Хоёроос дөрвөн байгууллагыг шалгуур тус бүрээр харьцуулна. */
    public List<CompareItem> compare(List<String> slugs) {
        List<String> wanted = slugs.stream().distinct().limit(4).toList();
        List<Company> found = companies.findBySlugIn(wanted);
        return wanted.stream()
                .flatMap(s -> found.stream().filter(c -> c.getSlug().equals(s) && c.isActive()))
                .map(c -> new CompareItem(CompanyDto.of(c), scores.breakdown(c.getId()), medianSalary(c)))
                .toList();
    }

    /** 5-аас доошгүй цалингийн мэдээлэлтэй бол нийт медиан цалин, эс бөгөөс null. */
    private Integer medianSalary(Company c) {
        List<Integer> v = salaries.findByCompanyIdAndStatus(c.getId(), ContentStatus.PUBLISHED).stream()
                .map(SalaryReport::getMonthlySalary).sorted().toList();
        return v.size() >= ScoreService.MIN_COUNT_TO_SHOW ? ScoreService.median(v) : null;
    }

    public record LatestReview(String companyName, String companySlug, double average, String jobTitle, String pros, java.time.Instant createdAt) {
    }

    public record Home(List<CompanyDto> top, List<LatestReview> latest, long companyCount, long reviewCount, long salaryCount) {
    }

    /** Нүүр хуудас: шилдэг 10 байгууллага, сүүлийн 6 үнэлгээ, нийт тоо. */
    public Home home() {
        List<LatestReview> latest = reviews.findTop30ByStatusOrderByCreatedAtDesc(ContentStatus.PUBLISHED).stream()
                .filter(r -> r.getCompany().isActive()).limit(6)
                .map(r -> new LatestReview(r.getCompany().getName(), r.getCompany().getSlug(),
                        r.getRatings().stream().mapToInt(ReviewRating::getStars).average().orElse(0), r.getJobTitle(), r.getPros(), r.getCreatedAt()))
                .toList();
        return new Home(search(new SearchFilters(null, null, null, null, "score", 10)), latest,
                companies.countByIsActiveTrue(), reviews.countByStatus(ContentStatus.PUBLISHED), salaries.countByStatus(ContentStatus.PUBLISHED));
    }
}
