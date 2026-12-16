package mn.review.api.scoring;

import java.util.List;

/** Байесын дундаж: цөөн үнэлгээтэй байгууллагын дунджийг сайтын нийт дундаж руу тэгшитгэнэ. */
public final class BayesianAverage {
    /** Тэгшитгэлийн хүч c: байгууллага бүрт нэмж тооцох ``дундаж'' үнэлгээний тоо. */
    public static final double DEFAULT_C = 5;

    public static double of(List<? extends Number> ratings, double siteAverage) {
        return of(ratings, siteAverage, DEFAULT_C);
    }

    private BayesianAverage() {
    }

    /** x = (c * mu + sum(s)) / (c + n). */
    public static double of(List<? extends Number> ratings, double siteAverage, double c) {
        double sum = 0;
        for (Number r : ratings) sum += r.doubleValue();
        return (c * siteAverage + sum) / (c + ratings.size());
    }
}
