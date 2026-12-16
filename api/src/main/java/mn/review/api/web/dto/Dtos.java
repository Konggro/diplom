package mn.review.api.web.dto;

import mn.review.api.domain.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** REST API-ийн хариу, хүсэлтийн өгөгдлийн бүтэц (DTO). Entity-г шууд гаргахгүй. */
public final class Dtos {
    private Dtos() {
    }

    public record CompanyDto(UUID id, String slug, String name, String registerNumber, String industry, String location,
                             String size, String description, String logoUrl, String website, boolean isActive,
                             boolean isVerified, Double overallScore, int reviewCount, Instant createdAt) {
        public static CompanyDto of(Company c) {
            return new CompanyDto(c.getId(), c.getSlug(), c.getName(), c.getRegisterNumber(), c.getIndustry(), c.getLocation(),
                    c.getSize(), c.getDescription(), c.getLogoUrl(), c.getWebsite(), c.isActive(), c.isVerified(),
                    c.getOverallScore(), c.getReviewCount(), c.getCreatedAt());
        }
    }

    public record CriterionRef(String code, String key, String name, int sortOrder) {
        public static CriterionRef of(Criterion c) {
            return new CriterionRef(c.getCode(), c.getKey(), c.getName(), c.getSortOrder());
        }
    }

    public record CriterionDto(UUID id, String code, String key, String name, int sortOrder, double weight, double[] pairwise) {
        public static CriterionDto of(Criterion c) {
            return new CriterionDto(c.getId(), c.getCode(), c.getKey(), c.getName(), c.getSortOrder(), c.getWeight(), c.getPairwise());
        }
    }

    public record RatingDto(int stars, CriterionRef criterion) {
    }

    public record ResponseDto(String body, Instant createdAt) {
    }

    public record ReviewDto(UUID id, String jobTitle, EmploymentStatus employmentStatus, String pros, String cons,
                            boolean isAnonymous, String authorName, ContentStatus status, String flagReason,
                            Instant createdAt, List<RatingDto> ratings, ResponseDto response) {
        public static ReviewDto of(Review r, boolean withResponse) {
            List<RatingDto> ratings = r.getRatings().stream()
                    .sorted(Comparator.comparingInt(x -> x.getCriterion().getSortOrder()))
                    .map(x -> new RatingDto(x.getStars(), CriterionRef.of(x.getCriterion()))).toList();
            CompanyResponse resp = withResponse ? r.getResponse() : null;
            return new ReviewDto(r.getId(), r.getJobTitle(), r.getEmploymentStatus(), r.getPros(), r.getCons(),
                    r.isAnonymous(), r.isAnonymous() ? null : r.getAuthorName(), r.getStatus(), r.getFlagReason(), r.getCreatedAt(), ratings,
                    resp == null ? null : new ResponseDto(resp.getBody(), resp.getCreatedAt()));
        }
    }

    public record SalaryDto(UUID id, String jobCategory, int monthlySalary, String experience, ContractType contractType,
                            Integer contractMonths, Integer probationMonths, boolean hasPenaltyClause, String extraDuties,
                            ContentStatus status, String flagReason, Instant createdAt) {
        public static SalaryDto of(SalaryReport s) {
            return new SalaryDto(s.getId(), s.getJobCategory(), s.getMonthlySalary(), s.getExperience(), s.getContractType(),
                    s.getContractMonths(), s.getProbationMonths(), s.isHasPenaltyClause(), s.getExtraDuties(), s.getStatus(),
                    s.getFlagReason(), s.getCreatedAt());
        }
    }

    public record InterviewDto(UUID id, String position, String stages, String questions, int difficulty,
                               InterviewResult result, boolean isAnonymous, String authorName, ContentStatus status,
                               String flagReason, Instant createdAt) {
        public static InterviewDto of(InterviewExperience i) {
            return new InterviewDto(i.getId(), i.getPosition(), i.getStages(), i.getQuestions(), i.getDifficulty(), i.getResult(),
                    i.isAnonymous(), i.isAnonymous() ? null : i.getAuthorName(), i.getStatus(), i.getFlagReason(), i.getCreatedAt());
        }
    }

    public record UserDto(UUID id, String phoneLast4, String displayName, Role role, UUID companyId, String companySlug,
                          String companyName, boolean isBlocked, Instant createdAt) {
        public static UserDto of(User u) {
            Company c = u.getCompany();
            return new UserDto(u.getId(), u.getPhoneLast4(), u.getDisplayName(), u.getRole(), c == null ? null : c.getId(),
                    c == null ? null : c.getSlug(), c == null ? null : c.getName(), u.isBlocked(), u.getCreatedAt());
        }
    }

    public record CriterionScore(String code, String key, String name, double weight, Double average) {
    }

    public record Breakdown(int reviewCount, boolean visible, Double stars, List<CriterionScore> criteria) {
    }

    public record SalaryStat(String category, int count, boolean visible, Integer min, Integer median, Integer max) {
    }

    public record ContractSummary(int n, int penalty, int probation, Double probationAvg, int extra, int permanent) {
    }

    public record ContractTypeShare(ContractType contractType, int count) {
    }

    public record Page<T>(long total, int page, int size, List<T> items) {
    }

    public record Message(String message) {
    }
}
