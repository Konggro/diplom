package mn.review.api.scoring;

import mn.review.api.domain.ContentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Оноо тооцох алгоритмын нэгжийн тест (AHP, Байесын дундаж, TOPSIS, бүрэн дамжлага). */
class ScoringTest {
    /** Олон улсын судалгаанд тулгуурласан хос харьцуулалтын матриц (Бүлэг 1, Хүснэгт 1.6). */
    static final double[][] LITERATURE = {
            {1, 1, 2, 2, 1, 2, 2},
            {1, 1, 2, 1, 1, 2, 2},
            {.5, .5, 1, 1, .5, 1, 1},
            {.5, 1, 1, 1, .5, 1, 1},
            {1, 1, 2, 2, 1, 2, 2},
            {.5, .5, 1, 1, .5, 1, 1},
            {.5, .5, 1, 1, .5, 1, 1}};
    static final double[] W = Ahp.compute(LITERATURE).weights();
    static final double[] SITE = {3, 3, 3, 3, 3, 3, 3};

    static double[] fill(double v) {
        double[] a = new double[7];
        java.util.Arrays.fill(a, v);
        return a;
    }

    static CompanyScorer.Rated r(double[] v, ContentStatus s) {
        return new CompanyScorer.Rated(s, v);
    }

    static CompanyScorer.Rated r(double[] v) {
        return r(v, ContentStatus.PUBLISHED);
    }

    /** Харьцангуй ач холбогдол w_i / w_j-ээс төгс нийцтэй матриц. */
    static double[][] fromWeights(double... w) {
        double[][] m = new double[w.length][w.length];
        for (int i = 0; i < w.length; i++)
            for (int j = 0; j < w.length; j++) m[i][j] = w[i] / w[j];
        return m;
    }

    @Nested
    @DisplayName("AHP")
    class AhpTests {
        @Test
        @DisplayName("1. Төгс нийцтэй матрицаас жинг сэргээнэ")
        void consistentMatrix() {
            Ahp.Result res = Ahp.compute(fromWeights(0.5, 0.3, 0.2));
            assertArrayEquals(new double[]{0.5, 0.3, 0.2}, res.weights(), 1e-9);
            assertEquals(0, res.cr(), 1e-9);
        }

        @Test
        @DisplayName("2. Сурах бичгийн 3x3 жишээ")
        void textbookExample() {
            Ahp.Result res = Ahp.compute(new double[][]{{1, 3, 5}, {1 / 3.0, 1, 3}, {1 / 5.0, 1 / 3.0, 1}});
            assertEquals(0.637, res.weights()[0], 1e-3);
            assertEquals(0.258, res.weights()[1], 1e-3);
            assertEquals(0.105, res.weights()[2], 1e-3);
            assertEquals(3.0385, res.lambdaMax(), 1e-3);
            assertEquals(0.033, res.cr(), 1e-3);
        }

        @Test
        @DisplayName("3. Мөчлөгтэй (A>B>C>A) матриц нийцгүй")
        void cyclicMatrixIsInconsistent() {
            assertFalse(Ahp.compute(new double[][]{{1, 5, 1 / 5.0}, {1 / 5.0, 1, 5}, {5, 1 / 5.0, 1}}).consistent());
        }

        @Test
        @DisplayName("4. Олон улсын судалгаанд тулгуурласан матрицаас жин гаргана (CR < 0.1)")
        void literatureWeights() {
            Ahp.Result res = Ahp.compute(LITERATURE);
            double[] rounded = java.util.Arrays.stream(res.weights()).map(w -> Math.round(w * 1000) / 1000.0).toArray();
            assertArrayEquals(new double[]{0.201, 0.185, 0.100, 0.113, 0.201, 0.100, 0.100}, rounded, 1e-9);
            assertEquals(7.050, res.lambdaMax(), 1e-3);
            assertEquals(0.0064, res.cr(), 1e-4);
            assertTrue(res.consistent());
        }

        @Test
        @DisplayName("5. Урвуу тэгш хэмгүй матрицад алдаа шиднэ")
        void nonReciprocalThrows() {
            assertThrows(IllegalArgumentException.class, () -> Ahp.compute(new double[][]{{1, 2}, {2, 1}}));
        }
    }

    @Nested
    @DisplayName("Байесын дундаж")
    class BayesTests {
        @Test
        @DisplayName("6. Ганц 5 одтой үнэлгээ сайтын дундаж руу татагдана")
        void singleReviewShrinks() {
            assertEquals(3.333, BayesianAverage.of(List.of(5), 3), 1e-3);
        }

        @Test
        @DisplayName("7. 100 ширхэг 5 одтой үнэлгээ 4.9-өөс их")
        void manyReviewsDominate() {
            assertTrue(BayesianAverage.of(Collections.nCopies(100, 5), 3) > 4.9);
        }

        @Test
        @DisplayName("8. Үнэлгээгүй үед сайтын дундаж")
        void noReviews() {
            assertEquals(3.4, BayesianAverage.of(List.<Integer>of(), 3.4), 1e-9);
        }
    }

    @Nested
    @DisplayName("Тогтмол жишиг цэгтэй TOPSIS")
    class TopsisTests {
        @Test
        @DisplayName("9. Бүгд 5, бүгд 1, бүгд 3")
        void extremes() {
            assertEquals(1, Topsis.fixedReference(fill(5), W), 1e-9);
            assertEquals(0, Topsis.fixedReference(fill(1), W), 1e-9);
            assertEquals(0.5, Topsis.fixedReference(fill(3), W), 1e-9);
        }

        @Test
        @DisplayName("10. Одны хуваарь руу хөрвүүлэх")
        void toStars() {
            assertEquals(1, Topsis.toStars(0));
            assertEquals(5, Topsis.toStars(1));
        }

        @Test
        @DisplayName("11. Их жинтэй шалгуурын өсөлт оноог илүү өсгөнө")
        void heavierCriterionMatters() {
            double[] a = fill(3), b = fill(3);
            a[0] = 5; // Ш1, жин 0.201
            b[5] = 5; // Ш6, жин 0.100
            assertTrue(Topsis.fixedReference(a, W) > Topsis.fixedReference(b, W));
        }

        @Test
        @DisplayName("12. Жингийн нийлбэр 1 биш бол алдаа шиднэ")
        void weightsMustSumToOne() {
            assertThrows(IllegalArgumentException.class, () -> Topsis.fixedReference(new double[]{3, 3}, new double[]{0.5, 0.6}));
        }
    }

    @Nested
    @DisplayName("Эрэмбэ солигдох (rank reversal)")
    class RankReversalTests {
        final double[] A = {3, 2}, B = {5, 1}, C = {2, 5}, w = {0.5, 0.5};

        @Test
        @DisplayName("13. Сонгодог TOPSIS-д C нэмэхэд A, B-ийн эрэмбэ солигдоно")
        void classicReverses() {
            assertEquals(List.of(0, 1), Topsis.rank(Topsis.classic(new double[][]{A, B}, w)));
            List<Integer> withC = Topsis.rank(Topsis.classic(new double[][]{A, B, C}, w));
            assertTrue(withC.indexOf(1) < withC.indexOf(0));
        }

        @Test
        @DisplayName("14. Тогтмол жишиг цэгтэй TOPSIS-д оноо өөрчлөгдөхгүй")
        void fixedIsStable() {
            assertEquals(0.383, Topsis.fixedReference(A, w), 1e-3);
            assertEquals(0.5, Topsis.fixedReference(B, w), 1e-3);
        }
    }

    @Nested
    @DisplayName("Бүрэн дамжлага")
    class PipelineTests {
        @Test
        @DisplayName("15. 5-аас цөөн үнэлгээтэй бол оноог нуух")
        void hiddenBelowFive() {
            assertFalse(CompanyScorer.score(List.of(r(fill(5))), SITE, W, BayesianAverage.DEFAULT_C).visible());
        }

        @Test
        @DisplayName("16. 2 төгс үнэлгээ 40 ширхэг 4.5 үнэлгээнээс доогуур")
        void fewPerfectBelowManyGood() {
            var few = CompanyScorer.score(Collections.nCopies(2, r(fill(5))), SITE, W, BayesianAverage.DEFAULT_C);
            var many = CompanyScorer.score(Collections.nCopies(40, r(fill(4.5))), SITE, W, BayesianAverage.DEFAULT_C);
            assertTrue(many.stars() > few.stars());
        }

        @Test
        @DisplayName("17. Маргаантай, хүчингүй, архивласан үнэлгээг тооцохгүй")
        void onlyPublishedCount() {
            List<CompanyScorer.Rated> base = new ArrayList<>(Collections.nCopies(5, r(fill(4))));
            List<CompanyScorer.Rated> withOthers = new ArrayList<>(base);
            withOthers.add(r(fill(1), ContentStatus.DISPUTED));
            withOthers.add(r(fill(1), ContentStatus.INVALID));
            withOthers.add(r(fill(1), ContentStatus.ARCHIVED));
            var a = CompanyScorer.score(withOthers, SITE, W, BayesianAverage.DEFAULT_C);
            var b = CompanyScorer.score(base, SITE, W, BayesianAverage.DEFAULT_C);
            assertEquals(b.stars(), a.stars(), 1e-9);
            assertEquals(5, a.reviewCount());
        }
    }
}
