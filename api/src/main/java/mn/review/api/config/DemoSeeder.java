package mn.review.api.config;

import mn.review.api.common.Catalog;
import mn.review.api.domain.*;
import mn.review.api.repository.*;
import mn.review.api.service.CryptoService;
import mn.review.api.service.ScoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Хөгжүүлэлтийн туршилтын өгөгдөл: хоосон өгөгдлийн санд зохиомол нэртэй 12 байгууллага, үнэлгээ, цалин,
 * ярилцлага үүсгэнэ. app.seed-demo=false үед ажиллахгүй. Шалгуурын жинг V2 migration тогтооно.
 */
@Component
public class DemoSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    private record Seed(String name, String industry, String location, String size, double quality, int count) {
    }

    private static final List<Seed> COMPANIES = List.of(
            new Seed("Тэнгэр Софт ХХК", "Мэдээллийн технологи", "Улаанбаатар", "51–200", 4.2, 14),
            new Seed("Хөх Толгой Финанс ХХК", "Банк, санхүү", "Улаанбаатар", "1000+", 3.6, 22),
            new Seed("Алтан Говь Майнинг ХХК", "Уул уурхай", "Өмнөговь", "1000+", 3.3, 17),
            new Seed("Сүүн Зам Логистик ХХК", "Тээвэр, логистик", "Улаанбаатар", "201–1000", 2.6, 9),
            new Seed("Нүүдэл Маркет ХХК", "Худалдаа", "Улаанбаатар", "201–1000", 2.9, 12),
            new Seed("Шинэ Барилга Групп ХХК", "Барилга", "Улаанбаатар", "201–1000", 2.3, 8),
            new Seed("Хангай Ногоон Үйлдвэр ХХК", "Үйлдвэрлэл", "Дархан-Уул", "51–200", 3.1, 6),
            new Seed("Цэнхэр Долгион Телеком ХХК", "Харилцаа холбоо", "Улаанбаатар", "1000+", 3.8, 19),
            new Seed("Мөнх Ухаан Академи ХХК", "Боловсрол", "Улаанбаатар", "11–50", 3.9, 5),
            new Seed("Эрүүл Ирээдүй Эмнэлэг ХХК", "Эрүүл мэнд", "Орхон", "51–200", 3.0, 4),
            new Seed("Тал Нутаг Зочид Буудал ХХК", "Зочид буудал, хоол үйлчилгээ", "Улаанбаатар", "51–200", 2.7, 3),
            new Seed("Од Код Стартап ХХК", "Мэдээллийн технологи", "Улаанбаатар", "1–10", 4.0, 2));

    private static final List<String> BANNED = List.of("тэнэг", "новш", "хогийн", "балай", "муу заяатан", "золиг", "гичий", "пизда", "fuck", "shit");

    private static final List<String> PROS = List.of(
            "Цалин цагтаа ордог, нэмэгдэл тодорхой.", "Хамт олон найрсаг, шинэ ажилтанд тусалдаг.",
            "Сургалт их зохион байгуулдаг, суралцах боломж сайн.", "Ажлын орчин цэвэрхэн, хамгаалах хэрэгсэл бүрэн өгдөг.",
            "Гэрээ тодорхой, нэмэлт цагийг тооцож өгдөг.", "Удирдлага санал хүсэлтийг сонсдог.",
            "Байршил ойр, унаа зохион байгуулдаг.", "Даатгал, нийгмийн хангамж бүрэн төлдөг.");
    private static final List<String> CONS = List.of(
            "Илүү цаг ихтэй, амралтын өдөр ажиллах тохиолдол гардаг.", "Цалин зах зээлийн дунджаас бага.",
            "Цалин заримдаа 1–2 долоо хоног хоцордог.", "Албан тушаал ахих боломж бага.",
            "Удирдлагын шийдвэр тогтворгүй, байнга өөрчлөгддөг.", "Туршилтын хугацаа урт, гэрээг сунгахгүй байх тохиолдол бий.",
            "Ажлын байрны тодорхойлолтод байхгүй ажил их өгдөг.", "Ачаалал их, хүн хүрэлцдэггүй.");
    private static final List<String> JOBS = List.of("Програм хангамжийн инженер", "Борлуулалт", "Нягтлан бодогч, санхүү",
            "Харилцагчийн үйлчилгээ", "Инженер, техникч", "Менежер, удирдлага", "Дадлагажигч");
    private static final Map<String, Integer> BASE_SALARY = Map.of("Програм хангамжийн инженер", 3_500_000, "Борлуулалт", 1_600_000,
            "Нягтлан бодогч, санхүү", 2_000_000, "Харилцагчийн үйлчилгээ", 1_300_000, "Инженер, техникч", 2_600_000,
            "Менежер, удирдлага", 3_200_000, "Дадлагажигч", 800_000);

    private final AppProperties props;
    private final CompanyRepository companies;
    private final CriterionRepository criteria;
    private final ReviewRepository reviews;
    private final SalaryReportRepository salaries;
    private final InterviewRepository interviews;
    private final CompanyResponseRepository responses;
    private final BannedWordRepository banned;
    private final CryptoService crypto;
    private final ScoreService scores;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    private long seed = 42;

    public DemoSeeder(AppProperties props, CompanyRepository companies, CriterionRepository criteria, ReviewRepository reviews,
                      SalaryReportRepository salaries, InterviewRepository interviews, CompanyResponseRepository responses,
                      BannedWordRepository banned, CryptoService crypto, ScoreService scores, JdbcTemplate jdbc, TransactionTemplate tx) {
        this.props = props;
        this.companies = companies;
        this.criteria = criteria;
        this.reviews = reviews;
        this.salaries = salaries;
        this.interviews = interviews;
        this.responses = responses;
        this.banned = banned;
        this.crypto = crypto;
        this.scores = scores;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** Давтагдах боломжтой санамсаргүй тоо (шугаман конгруэнт генератор). */
    private double rand() {
        seed = (seed * 1103515245L + 12345L) % (1L << 31);
        return seed / (double) (1L << 31);
    }

    private <T> T pick(List<T> list) {
        return list.get((int) Math.floor(rand() * list.size()));
    }

    private static int clampStar(double x) {
        return (int) Math.max(1, Math.min(5, Math.round(x)));
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!props.seedDemo() || companies.count() > 0) return;
        log.info("Туршилтын өгөгдөл үүсгэж байна...");
        tx.executeWithoutResult(s -> seedAll());
        int n = scores.recalcAll();
        log.info("Туршилтын өгөгдөл: {} байгууллага.", n);
    }

    private void seedAll() {
        List<Criterion> list = criteria.findAllByOrderBySortOrderAsc();
        for (String w : BANNED) {
            BannedWord b = new BannedWord();
            b.setWord(w);
            banned.save(b);
        }
        Instant now = Instant.now();
        for (int i = 0; i < COMPANIES.size(); i++) {
            Seed sd = COMPANIES.get(i);
            Company c = new Company();
            c.setName(sd.name());
            c.setSlug(Catalog.slugify(sd.name()) + "-" + (i + 1));
            c.setRegisterNumber(String.valueOf(5_000_000 + i * 1373));
            c.setIndustry(sd.industry());
            c.setLocation(sd.location());
            c.setSize(sd.size());
            c.setDescription(sd.name() + " нь " + sd.industry().toLowerCase() + " салбарт үйл ажиллагаа явуулдаг. (Туршилтын өгөгдөл)");
            c.setWebsite("https://example.mn/" + (i + 1));
            c.setVerified(i == 0);
            c = companies.save(c);

            for (int r = 0; r < sd.count(); r++) {
                Review review = new Review();
                review.setCompany(c);
                review.setAuthorKey(crypto.hmac("author:seed-user-" + i + "-" + r + ":" + c.getId()));
                for (int j = 0; j < list.size(); j++) {
                    double bias = (j == 1 && sd.quality() < 3) ? -0.6 : 0;
                    review.getRatings().add(new ReviewRating(review, list.get(j), clampStar(sd.quality() + (rand() - 0.5) * 2.4 + bias)));
                }
                Instant created = now.minus(Duration.ofDays((long) Math.floor(rand() * 700)));
                review.setJobTitle(pick(JOBS));
                review.setEmploymentStatus(rand() > 0.4 ? EmploymentStatus.CURRENT : EmploymentStatus.FORMER);
                review.setPros(pick(PROS));
                review.setCons(pick(CONS));
                review.setAnonymous(rand() > 0.2);
                review = reviews.saveAndFlush(review);
                jdbc.update("update reviews set created_at = ?, updated_at = ? where id = ?", Timestamp.from(created), Timestamp.from(created), review.getId());
                if (i == 0 && r < 2) {
                    CompanyResponse resp = new CompanyResponse();
                    resp.setReview(review);
                    resp.setCompany(c);
                    resp.setBody("Санал хүсэлтэд баярлалаа. Илүү цагийн асуудлыг энэ улиралд шийдэхээр ажиллаж байна.");
                    responses.save(resp);
                }
            }

            int salaryN = Math.max(2, (int) Math.round(sd.count() * 0.9));
            for (int s = 0; s < salaryN; s++) {
                String job = s < 6 ? JOBS.get(i % 3) : pick(JOBS);
                double base = BASE_SALARY.get(job) * (0.8 + sd.quality() / 10);
                SalaryReport rep = new SalaryReport();
                rep.setCompany(c);
                rep.setAuthorKey(crypto.hmac("author:seed-salary-" + i + "-" + s + ":" + c.getId()));
                rep.setJobCategory(job);
                rep.setMonthlySalary((int) (Math.round(base * (0.75 + rand() * 0.6) / 50_000) * 50_000));
                rep.setExperience(pick(List.of("1 жилээс бага", "1–3 жил", "3–5 жил", "5–10 жил")));
                rep.setContractType(job.equals("Дадлагажигч") ? ContractType.INTERNSHIP : rand() > 0.3 ? ContractType.PERMANENT : ContractType.FIXED_TERM);
                rep.setContractMonths(rand() > 0.5 ? 12 : null);
                rep.setProbationMonths(rand() > 0.3 ? pick(List.of(1, 3, 6)) : null);
                rep.setHasPenaltyClause(rand() > 0.75);
                rep.setExtraDuties(rand() > 0.7 ? "Агуулахын тооллогод оролцуулдаг" : null);
                salaries.save(rep);
            }

            for (int k = 0; k < Math.min(4, (int) Math.ceil(sd.count() / 4.0)); k++) {
                InterviewExperience ie = new InterviewExperience();
                ie.setCompany(c);
                ie.setAuthorKey(crypto.hmac("author:seed-int-" + i + "-" + k + ":" + c.getId()));
                ie.setPosition(pick(JOBS));
                ie.setStages(pick(List.of("Анкет → Утсаар ярилцлага → Ганцаарчилсан ярилцлага", "Анкет → Тест → Удирдлагатай ярилцлага", "Ганцаарчилсан ярилцлага")));
                ie.setQuestions(pick(List.of("Яагаад манай байгууллагыг сонгосон бэ? Өмнөх ажлаасаа яагаад гарсан бэ?",
                        "SQL-ийн JOIN-ийн төрлүүдийг тайлбарла. Жижиг даалгавар өгсөн.",
                        "Цалингийн хүлээлт хэд вэ? Илүү цагаар ажиллах боломжтой юу?")));
                ie.setDifficulty(1 + (int) Math.floor(rand() * 5));
                ie.setResult(pick(List.of(InterviewResult.OFFER, InterviewResult.REJECTED, InterviewResult.NO_RESPONSE)));
                interviews.save(ie);
            }
        }
    }
}
