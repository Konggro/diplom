package mn.review.api.scoring;

/**
 * AHP (Analytic Hierarchy Process): хос харьцуулалтын матрицаас шалгуурын жин,
 * хамгийн их хувийн утга, нийцлийн индекс (CI), нийцлийн харьцааг (CR) тооцно.
 */
public final class Ahp {
    /** Саатигийн санамсаргүй матрицын дундаж индекс RI, n = 1..10. */
    public static final double[] RANDOM_INDEX = {0, 0, 0.58, 0.90, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49};
    public static final double CR_THRESHOLD = 0.1;

    public record Result(double[] weights, double lambdaMax, double ci, double cr) {
        public boolean consistent() {
            return cr < CR_THRESHOLD;
        }
    }

    private Ahp() {
    }

    /** Матриц квадрат, диагональ нь 1, элементүүд эерэг, урвуу тэгш хэмтэй (a_ji = 1/a_ij) эсэхийг шалгана. */
    public static void validate(double[][] m) {
        int n = m.length;
        for (int i = 0; i < n; i++) {
            if (m[i].length != n) throw new IllegalArgumentException("Matrix must be square");
            if (Math.abs(m[i][i] - 1) > 1e-9) throw new IllegalArgumentException("Diagonal must be 1");
            for (int j = 0; j < n; j++) {
                if (!(m[i][j] > 0)) throw new IllegalArgumentException("Elements must be positive");
                if (Math.abs(m[i][j] * m[j][i] - 1) > 1e-6) throw new IllegalArgumentException("Matrix must be reciprocal");
            }
        }
    }

    /** Хувийн векторыг зэрэгт дэвшүүлэх (power iteration) аргаар олно. */
    public static Result compute(double[][] m) {
        validate(m);
        int n = m.length;
        double[] w = new double[n];
        java.util.Arrays.fill(w, 1.0 / n);
        for (int iter = 0; iter < 1000; iter++) {
            double[] next = multiply(m, w);
            double sum = 0;
            for (double v : next) sum += v;
            double diff = 0;
            for (int i = 0; i < n; i++) {
                next[i] /= sum;
                diff = Math.max(diff, Math.abs(next[i] - w[i]));
            }
            w = next;
            if (diff < 1e-12) break;
        }
        double[] mw = multiply(m, w);
        double lambdaMax = 0;
        for (int i = 0; i < n; i++) lambdaMax += mw[i] / w[i];
        lambdaMax /= n;
        double ci = n > 2 ? (lambdaMax - n) / (n - 1) : 0;
        double ri = RANDOM_INDEX[n - 1];
        double cr = ri == 0 ? 0 : Math.max(ci / ri, 0);
        return new Result(w, lambdaMax, ci, cr);
    }

    private static double[] multiply(double[][] m, double[] w) {
        double[] r = new double[w.length];
        for (int i = 0; i < m.length; i++)
            for (int j = 0; j < w.length; j++) r[i] += m[i][j] * w[j];
        return r;
    }
}
