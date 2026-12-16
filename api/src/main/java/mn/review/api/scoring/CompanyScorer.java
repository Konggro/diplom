package mn.review.api.scoring;

import mn.review.api.domain.ContentStatus;

import java.util.List;

/**
 * ScoreCalculator: AHP жин + Байесын дундаж + тогтмол жишиг цэгтэй TOPSIS.
 * Өгөгдлийн сангаас хамааралгүй цэвэр тооцоолол тул нэгжийн тестээр шалгахад хялбар.
 */
public final class CompanyScorer {
    /** k-нэрээ нууцлалт: 5-аас цөөн үнэлгээтэй байгууллагын оноог харуулахгүй. */
    public static final int MIN_REVIEWS_TO_SHOW = 5;

    /** Нэг үнэлгээ: төлөв ба шалгуур тус бүрийн од. */
    public record Rated(ContentStatus status, double[] stars) {
    }

    public record Score(int reviewCount, boolean visible, double[] averages, double closeness, double stars) {
    }

    private CompanyScorer() {
    }

    /**
     * @param ratings      үнэлгээнүүд; зөвхөн нийтлэгдсэн (PUBLISHED) үнэлгээг тооцно
     * @param siteAverages сайтын шалгуур тус бүрийн дундаж (Байесын дунджийн mu)
     * @param weights      AHP жин
     */
    public static Score score(List<Rated> ratings, double[] siteAverages, double[] weights, double c) {
        List<double[]> rows = ratings.stream().filter(r -> r.status() == ContentStatus.PUBLISHED).map(Rated::stars).toList();
        int n = weights.length;
        double[] averages = new double[n];
        for (int j = 0; j < n; j++) {
            final int col = j;
            averages[j] = BayesianAverage.of(rows.stream().map(r -> r[col]).toList(), siteAverages[j], c);
        }
        double closeness = Topsis.fixedReference(averages, weights);
        return new Score(rows.size(), rows.size() >= MIN_REVIEWS_TO_SHOW, averages, closeness, Topsis.toStars(closeness));
    }
}
