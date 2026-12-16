package mn.review.api.scoring;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** TOPSIS арга: тогтмол жишиг цэгтэй хувилбар (системд ашиглана) ба сонгодог хувилбар (харьцуулалтад). */
public final class Topsis {
    public static final double RATING_MIN = 1;
    public static final double RATING_MAX = 5;

    private Topsis() {
    }

    static void checkWeights(double[] w) {
        double s = 0;
        for (double x : w) {
            if (x < 0) throw new IllegalArgumentException("Weights must be non-negative");
            s += x;
        }
        if (Math.abs(s - 1) > 1e-6) throw new IllegalArgumentException("Weights must sum to 1");
    }

    /**
     * Тогтмол жишиг цэгтэй TOPSIS: A+ = 5, A- = 1 тул оноо нь зөвхөн тухайн байгууллагын
     * өөрийн утга болон жингээс хамаарч, шинэ байгууллага нэмэгдэхэд өөрчлөгдөхгүй.
     */
    public static double fixedReference(double[] values, double[] weights) {
        if (values.length != weights.length) throw new IllegalArgumentException("Length mismatch");
        checkWeights(weights);
        double dPlus = 0, dMinus = 0;
        for (int j = 0; j < values.length; j++) {
            double x = Math.min(Math.max(values[j], RATING_MIN), RATING_MAX);
            double r = (x - RATING_MIN) / (RATING_MAX - RATING_MIN); // r_ij
            double v = weights[j] * r;                                  // v_ij = w_j r_ij
            dPlus += Math.pow(v - weights[j], 2);                       // идеал цэг: w_j
            dMinus += v * v;                                            // анти-идеал цэг: 0
        }
        dPlus = Math.sqrt(dPlus);
        dMinus = Math.sqrt(dMinus);
        return dPlus + dMinus == 0 ? 0 : dMinus / (dPlus + dMinus);
    }

    /** Ойролцоо байдлыг 1--5 одны хуваарьт хөрвүүлнэ: 1 + 4C. */
    public static double toStars(double closeness) {
        return RATING_MIN + (RATING_MAX - RATING_MIN) * closeness;
    }

    /** Сонгодог TOPSIS: вектор нормчлол, идеал ба анти-идеал цэгийг хувилбаруудаас авна. */
    public static double[] classic(double[][] matrix, double[] weights) {
        checkWeights(weights);
        int n = weights.length, m = matrix.length;
        double[] norms = new double[n];
        for (int j = 0; j < n; j++) {
            double s = 0;
            for (double[] row : matrix) s += row[j] * row[j];
            norms[j] = Math.sqrt(s);
        }
        double[][] v = new double[m][n];
        double[] best = new double[n], worst = new double[n];
        java.util.Arrays.fill(best, Double.NEGATIVE_INFINITY);
        java.util.Arrays.fill(worst, Double.POSITIVE_INFINITY);
        for (int i = 0; i < m; i++)
            for (int j = 0; j < n; j++) {
                v[i][j] = weights[j] * matrix[i][j] / norms[j];
                best[j] = Math.max(best[j], v[i][j]);
                worst[j] = Math.min(worst[j], v[i][j]);
            }
        double[] c = new double[m];
        for (int i = 0; i < m; i++) {
            double sp = 0, sm = 0;
            for (int j = 0; j < n; j++) {
                sp += Math.pow(v[i][j] - best[j], 2);
                sm += Math.pow(v[i][j] - worst[j], 2);
            }
            sp = Math.sqrt(sp);
            sm = Math.sqrt(sm);
            c[i] = sp + sm == 0 ? 0 : sm / (sp + sm);
        }
        return c;
    }

    /** Онооны ихээс бага руу эрэмбэлсэн индексүүд. */
    public static List<Integer> rank(double[] scores) {
        return new ArrayList<>(IntStream.range(0, scores.length).boxed()
                .sorted(Comparator.comparingDouble((Integer i) -> scores[i]).reversed()).toList());
    }
}
