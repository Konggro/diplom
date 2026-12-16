// Дипломын ажлын Хүснэгт 4.4-т жагсаасан 19 нэгжийн тест.
// Тест бүрийн дугаар хүснэгтийн дугаартай ижил.

import { describe, expect, it } from "vitest";
import { aggregateGeometric, ahp, fromUpperTriangle } from "./ahp.ts";
import { DEFAULT_WEIGHTS, fromVector, toVector, type Ratings } from "./criteria.ts";
import { scoreCompany, type ReviewInput } from "./company-score.ts";
import { bayesianMean, eNps, timeWeight, wilsonLowerBound } from "./stats.ts";
import { classicTopsis, fixedTopsis, rank, toStars } from "./topsis.ts";

// Бүх шалгуураар ижил x оноотой үнэлгээ
const all = (x: number): Ratings => fromVector(Array(7).fill(x));
const W = toVector(DEFAULT_WEIGHTS);

describe("AHP", () => {
  // 1
  it("1. Төгс нийцтэй матрицаас жинг яг сэргээж, CR = 0 гарна", () => {
    const w = [0.5, 0.3, 0.2];
    const m = w.map((wi) => w.map((wj) => wi / wj)); // a[i][j] = w[i] / w[j]
    const r = ahp(m);
    r.weights.forEach((x, i) => expect(x).toBeCloseTo(w[i], 9));
    expect(r.cr).toBeCloseTo(0, 9);
  });

  // 2
  it("2. Сурах бичгийн 3x3 жишээтэй таарна", () => {
    const r = ahp(fromUpperTriangle(3, [3, 5, 3]));
    expect(r.weights[0]).toBeCloseTo(0.637, 3);
    expect(r.weights[1]).toBeCloseTo(0.258, 3);
    expect(r.weights[2]).toBeCloseTo(0.105, 3);
    expect(r.lambdaMax).toBeCloseTo(3.0385, 3);
    expect(r.cr).toBeCloseTo(0.033, 3);
    expect(r.consistent).toBe(true);
  });

  // 3
  it("3. Мөчлөгтэй (A>B>C>A) матрицыг нийцгүй гэж тэмдэглэнэ", () => {
    const r = ahp(fromUpperTriangle(3, [5, 1 / 5, 5]));
    expect(r.consistent).toBe(false);
  });

  // 4
  it("4. Судалгааны хариултаас урвуу тэгш хэмтэй матриц байгуулна", () => {
    const m = fromUpperTriangle(4, [2, 3, 4, 5, 6, 7]);
    for (let i = 0; i < 4; i++) {
      expect(m[i][i]).toBe(1);
      for (let j = 0; j < 4; j++) expect(m[j][i]).toBeCloseTo(1 / m[i][j], 12);
    }
    expect(m[0][3]).toBe(4);
  });

  // 5
  it("5. Хоёр шинжээчийн (4 ба 1) геометр дундаж 2 гарна", () => {
    const g = aggregateGeometric([fromUpperTriangle(2, [4]), fromUpperTriangle(2, [1])]);
    expect(g[0][1]).toBeCloseTo(2, 12);
    expect(g[1][0]).toBeCloseTo(0.5, 12);
  });

  // 6
  it("6. Урвуу тэгш хэмгүй матриц өгвөл алдаа шиднэ", () => {
    expect(() =>
      ahp([
        [1, 3],
        [3, 1],
      ]),
    ).toThrow();
  });
});

describe("Тогтмол идеал TOPSIS", () => {
  // 7
  it("7. Бүгд 5 бол 1, бүгд 1 бол 0, бүгд 3 бол 0.5", () => {
    expect(fixedTopsis(Array(7).fill(5), W)).toBeCloseTo(1, 12);
    expect(fixedTopsis(Array(7).fill(1), W)).toBeCloseTo(0, 12);
    expect(fixedTopsis(Array(7).fill(3), W)).toBeCloseTo(0.5, 12);
  });

  // 8
  it("8. Од руу хөрвүүлэх: 0 бол 1 од, 1 бол 5 од", () => {
    expect(toStars(0)).toBe(1);
    expect(toStars(1)).toBe(5);
  });

  // 9
  it("9. Цалин (жин 0.20) өсөх нь аюулгүй байдал (жин 0.10) өсөхөөс илүү оноо нэмнэ", () => {
    const pay = Array(7).fill(3);
    pay[0] = 5; // зөвхөн цалинг 3-аас 5 болгоно
    const safety = Array(7).fill(3);
    safety[6] = 5; // зөвхөн аюулгүй байдлыг 3-аас 5 болгоно
    expect(fixedTopsis(pay, W)).toBeGreaterThan(fixedTopsis(safety, W));
  });
});

describe("Эрэмбэ солигдох (rank reversal)", () => {
  const w = [0.5, 0.5];
  const A = [3, 2];
  const B = [5, 1];
  const C = [2, 5];

  // 10
  it("10. Сонгодог TOPSIS-д C нэмэхэд A > B байсан нь B > A болно", () => {
    const [a1, b1] = classicTopsis([A, B], w);
    expect(a1).toBeGreaterThan(b1);
    const [a2, b2] = classicTopsis([A, B, C], w);
    expect(b2).toBeGreaterThan(a2);
  });

  // 11
  it("11. Тогтмол TOPSIS-д A = 0.383, B = 0.500, бусад компаниас хамаарахгүй", () => {
    expect(fixedTopsis(A, w)).toBeCloseTo(0.383, 3);
    expect(fixedTopsis(B, w)).toBeCloseTo(0.5, 3);
    expect(fixedTopsis(C, w)).toBeCloseTo(0.579, 3);
  });

  // 12
  it("12. rank() функц индексүүдийг сайнаас муу руу эрэмбэлнэ", () => {
    expect(rank([0.2, 0.9, 0.5])).toEqual([1, 2, 0]);
  });
});

describe("Статистик туслах функцууд", () => {
  // 13
  it("13. Хугацааны жин 0, 24, 48 сард 1, 0.5, 0.25 байна", () => {
    expect(timeWeight(0)).toBe(1);
    expect(timeWeight(24)).toBeCloseTo(0.5, 12);
    expect(timeWeight(48)).toBeCloseTo(0.25, 12);
  });

  // 14
  it("14. Bayes дундаж: 1 сэтгэгдэлтэй бол 3.33, 100 сэтгэгдэлтэй бол 4.8-аас их", () => {
    expect(bayesianMean([{ value: 5, weight: 1 }], 3)).toBeCloseTo(3.33, 2);
    const many = Array.from({ length: 100 }, () => ({ value: 5, weight: 1 }));
    expect(bayesianMean(many, 3)).toBeGreaterThan(4.8);
  });

  // 15
  it("15. Wilson-ы доод хязгаар: 95/100 нь 2/2-оос их, 0.888; n = 0 бол 0", () => {
    expect(wilsonLowerBound(95, 100)).toBeGreaterThan(wilsonLowerBound(2, 2));
    expect(wilsonLowerBound(95, 100)).toBeCloseTo(0.888, 3);
    expect(wilsonLowerBound(0, 0)).toBe(0);
  });

  // 16
  it("16. eNPS = дэмжигчийн хувь хасах шүүмжлэгчийн хувь", () => {
    // 5 дэмжигч, 3 төвийг сахисан, 2 шүүмжлэгч -> 50% - 20% = 30
    expect(eNps([10, 10, 9, 9, 9, 8, 8, 7, 6, 3])).toBeCloseTo(30, 12);
  });
});

describe("Бүрэн дамжлага", () => {
  const site = all(3); // сайтын дундаж бүх шалгуураар 3
  const review = (x: number, ageMonths = 0): ReviewInput => ({ ratings: all(x), ageMonths });

  // 17
  it("17. 5-аас цөөн сэтгэгдэлтэй бол visible = false", () => {
    const s = scoreCompany([review(5), review(4)], site, DEFAULT_WEIGHTS);
    expect(s.visible).toBe(false);
  });

  // 18
  it("18. 4.5 үнэлгээтэй 40 сэтгэгдэл нь 2 төгс сэтгэгдлээс өндөр оноо авна", () => {
    const two = scoreCompany([review(5), review(5)], site, DEFAULT_WEIGHTS);
    const forty = scoreCompany(
      Array.from({ length: 40 }, () => review(4.5)),
      site,
      DEFAULT_WEIGHTS,
    );
    expect(forty.stars).toBeGreaterThan(two.stars);
  });

  // 19
  it("19. 5 шинэ (5 од) сэтгэгдэл 5 хуучин (60 сар, 1 од) сэтгэгдлийг давамгайлж 3-аас дээш од авна", () => {
    const reviews = [
      ...Array.from({ length: 5 }, () => review(5, 0)),
      ...Array.from({ length: 5 }, () => review(1, 60)),
    ];
    const s = scoreCompany(reviews, site, DEFAULT_WEIGHTS);
    expect(s.stars).toBeGreaterThan(3);
  });
});
