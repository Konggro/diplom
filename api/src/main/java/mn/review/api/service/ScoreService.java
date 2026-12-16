package mn.review.api.service;

import mn.review.api.domain.*;
import mn.review.api.repository.CompanyRepository;
import mn.review.api.repository.CriterionRepository;
import mn.review.api.repository.ReviewRepository;
import mn.review.api.repository.SalaryReportRepository;
import mn.review.api.scoring.BayesianAverage;
import mn.review.api.scoring.CompanyScorer;
import mn.review.api.web.dto.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * UC-15 Байгууллагын оноо тооцоолох. Үнэлгээ нийтлэгдэх, засагдах, устгагдах бүрт зөвхөн тухайн
 * байгууллагын оноог дахин тооцно (тогтмол жишиг цэгтэй TOPSIS тул бусад байгууллагад нөлөөлөхгүй).
 */
@Service
public class ScoreService {
    /** Цалингийн статистик, гэрээний нөхцөлийг харуулах доод хязгаар (k = 5). */
    public static final int MIN_COUNT_TO_SHOW = 5;

    private final CriterionRepository criteria;
    private final ReviewRepository reviews;
    private final CompanyRepository companies;
    private final SalaryReportRepository salaries;

    public ScoreService(CriterionRepository criteria, ReviewRepository reviews, CompanyRepository companies, SalaryReportRepository salaries) {
        this.criteria = criteria;
        this.reviews = reviews;
        this.companies = companies;
        this.salaries = salaries;
    }

    public List<Criterion> criteria() {
        return criteria.findAllByOrderBySortOrderAsc();
    }

    /** Сайтын бүх нийтлэгдсэн үнэлгээний шалгуур тус бүрийн дундаж (Байесын дунджийн mu). */
    public double[] siteAverages(List<Criterion> list) {
        Map<UUID, Double> byId = new HashMap<>();
        for (Object[] row : reviews.siteAverages()) byId.put((UUID) row[0], ((Number) row[1]).doubleValue());
        return list.stream().mapToDouble(c -> byId.getOrDefault(c.getId(), 3.0)).toArray();
    }

    @Transactional(readOnly = true)
    public Breakdown breakdown(UUID companyId) {
        List<Criterion> list = criteria();
        return breakdown(companyId, list, siteAverages(list));
    }

    private Breakdown breakdown(UUID companyId, List<Criterion> list, double[] site) {
        double[] weights = list.stream().mapToDouble(Criterion::getWeight).toArray();
        List<CompanyScorer.Rated> rows = new ArrayList<>();
        for (Review r : reviews.findByCompanyIdAndStatus(companyId, ContentStatus.PUBLISHED)) {
            double[] stars = new double[list.size()];
            for (ReviewRating rr : r.getRatings())
                for (int j = 0; j < list.size(); j++)
                    if (list.get(j).getId().equals(rr.getCriterion().getId())) stars[j] = rr.getStars();
            rows.add(new CompanyScorer.Rated(r.getStatus(), stars));
        }
        CompanyScorer.Score s = CompanyScorer.score(rows, site, normalize(weights), BayesianAverage.DEFAULT_C);
        List<CriterionScore> cs = new ArrayList<>();
        for (int j = 0; j < list.size(); j++) {
            Criterion c = list.get(j);
            cs.add(new CriterionScore(c.getCode(), c.getKey(), c.getName(), c.getWeight(), s.visible() ? s.averages()[j] : null));
        }
        return new Breakdown(s.reviewCount(), s.visible(), s.visible() ? s.stars() : null, cs);
    }

    /** Өгөгдлийн санд хадгалсан жинг 1 болгон нормчилно (бөөрөнхийлөлтийн алдаанаас сэргийлэх). */
    private static double[] normalize(double[] w) {
        double s = Arrays.stream(w).sum();
        return Arrays.stream(w).map(x -> x / s).toArray();
    }

    @Transactional
    public void recalc(UUID companyId) {
        Breakdown b = breakdown(companyId);
        Company c = companies.findById(companyId).orElseThrow();
        c.setReviewCount(b.reviewCount());
        c.setOverallScore(b.stars());
    }

    /** UC-14: шалгуурын жин өөрчлөгдсөний дараа бүх байгууллагын оноог дахин тооцно. */
    @Transactional
    public int recalcAll() {
        List<Criterion> list = criteria();
        double[] site = siteAverages(list);
        List<Company> all = companies.findAll();
        for (Company c : all) {
            Breakdown b = breakdown(c.getId(), list, site);
            c.setReviewCount(b.reviewCount());
            c.setOverallScore(b.stars());
        }
        return all.size();
    }

    /** Ангилал тус бүрийн цалингийн статистик. 5-аас цөөн бол тоог нууна (k-нэрээ нууцлалт). */
    @Transactional(readOnly = true)
    public List<SalaryStat> salaryStats(UUID companyId) {
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (SalaryReport s : salaries.findByCompanyIdAndStatus(companyId, ContentStatus.PUBLISHED))
            groups.computeIfAbsent(s.getJobCategory(), k -> new ArrayList<>()).add(s.getMonthlySalary());
        return groups.entrySet().stream().map(e -> {
            List<Integer> v = e.getValue().stream().sorted().toList();
            boolean visible = v.size() >= MIN_COUNT_TO_SHOW;
            return new SalaryStat(e.getKey(), v.size(), visible, visible ? v.getFirst() : null, visible ? median(v) : null, visible ? v.getLast() : null);
        }).sorted(Comparator.comparingInt(SalaryStat::count).reversed()).toList();
    }

    public static int median(List<Integer> sorted) {
        int m = sorted.size() / 2;
        return sorted.size() % 2 == 1 ? sorted.get(m) : (int) Math.round((sorted.get(m - 1) + sorted.get(m)) / 2.0);
    }

    @Transactional(readOnly = true)
    public ContractSummary contractSummary(UUID companyId) {
        List<SalaryReport> rows = salaries.findByCompanyIdAndStatus(companyId, ContentStatus.PUBLISHED);
        int n = rows.size();
        if (n < MIN_COUNT_TO_SHOW) return null;
        List<SalaryReport> prob = rows.stream().filter(r -> r.getProbationMonths() != null && r.getProbationMonths() > 0).toList();
        Double probAvg = prob.isEmpty() ? null : Math.round(prob.stream().mapToInt(SalaryReport::getProbationMonths).average().orElse(0) * 10) / 10.0;
        return new ContractSummary(n,
                pct(rows.stream().filter(SalaryReport::isHasPenaltyClause).count(), n),
                pct(prob.size(), n), probAvg,
                pct(rows.stream().filter(r -> r.getExtraDuties() != null && !r.getExtraDuties().isBlank()).count(), n),
                pct(rows.stream().filter(r -> r.getContractType() == ContractType.PERMANENT).count(), n));
    }

    @Transactional(readOnly = true)
    public List<ContractTypeShare> contractTypes(UUID companyId) {
        List<SalaryReport> rows = salaries.findByCompanyIdAndStatus(companyId, ContentStatus.PUBLISHED);
        if (rows.size() < MIN_COUNT_TO_SHOW) return List.of();
        Map<ContractType, Integer> m = new EnumMap<>(ContractType.class);
        rows.forEach(r -> m.merge(r.getContractType(), 1, Integer::sum));
        return m.entrySet().stream().map(e -> new ContractTypeShare(e.getKey(), e.getValue())).toList();
    }

    private static int pct(long k, int n) {
        return (int) Math.round(100.0 * k / n);
    }
}
