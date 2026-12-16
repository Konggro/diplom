// TOPSIS арга: сайтад ашиглах тогтмол идеал цэгтэй хувилбар,
// мөн харьцуулах зорилгоор сонгодог хувилбар.

import { RATING_MAX, RATING_MIN } from "./criteria.ts";

// Жин сөрөг биш, нийлбэр нь 1 байх ёстой.
export function checkWeights(weights: number[]): void {
  if (weights.some((w) => !(w >= 0))) throw new Error("Жин сөрөг байж болохгүй");
  const sum = weights.reduce((a, b) => a + b, 0);
  if (Math.abs(sum - 1) > 1e-6) throw new Error(`Жингийн нийлбэр 1 байх ёстой (одоо ${sum})`);
}

// Тогтмол идеал цэгтэй TOPSIS: идеал цэг нь бүх шалгуураар 5, эсрэг идеал нь бүх шалгуураар 1.
// Оноо зөвхөн тухайн компанийн өөрийн утгаас хамаарна, бусад компани нөлөөлөхгүй.
export function fixedTopsis(
  values: number[],
  weights: number[],
  min = RATING_MIN,
  max = RATING_MAX,
): number {
  if (values.length !== weights.length) throw new Error("Утга, жингийн тоо таарахгүй байна");
  checkWeights(weights);
  let dPlus = 0; // идеал цэг хүртэлх зай
  let dMinus = 0; // эсрэг идеал цэг хүртэлх зай
  values.forEach((x, j) => {
    const r = (Math.min(Math.max(x, min), max) - min) / (max - min); // 0..1 болгоно
    const v = weights[j] * r;
    dPlus += (weights[j] - v) ** 2;
    dMinus += v ** 2;
  });
  dPlus = Math.sqrt(dPlus);
  dMinus = Math.sqrt(dMinus);
  return dPlus + dMinus === 0 ? 0 : dMinus / (dPlus + dMinus);
}

// Ойролцоо байдлын коэффициентыг (0..1) од (1..5) болгоно.
export const toStars = (cc: number): number => RATING_MIN + (RATING_MAX - RATING_MIN) * cc;

// Сонгодог TOPSIS: вектороор нормчилж, идеал цэгийг тухайн үеийн компаниудаас авна.
// Тиймээс шинэ компани нэмэгдэхэд бусдын эрэмбэ солигдож болно (rank reversal).
// Мөр бүр нэг компани. Компани бүрийн ойролцоо байдлын коэффициентыг буцаана.
export function classicTopsis(matrix: number[][], weights: number[]): number[] {
  checkWeights(weights);
  const n = weights.length;
  const norms = Array.from({ length: n }, (_, j) =>
    Math.sqrt(matrix.reduce((s, row) => s + row[j] ** 2, 0)),
  );
  const v = matrix.map((row) =>
    row.map((x, j) => (norms[j] === 0 ? 0 : (weights[j] * x) / norms[j])),
  );
  const best = Array.from({ length: n }, (_, j) => Math.max(...v.map((r) => r[j])));
  const worst = Array.from({ length: n }, (_, j) => Math.min(...v.map((r) => r[j])));
  return v.map((row) => {
    const dPlus = Math.sqrt(row.reduce((s, x, j) => s + (x - best[j]) ** 2, 0));
    const dMinus = Math.sqrt(row.reduce((s, x, j) => s + (x - worst[j]) ** 2, 0));
    return dPlus + dMinus === 0 ? 0 : dMinus / (dPlus + dMinus);
  });
}

// Онооны индексүүдийг сайнаас муу руу эрэмбэлнэ.
export const rank = (scores: number[]): number[] =>
  scores
    .map((s, i) => ({ s, i }))
    .sort((a, b) => b.s - a.s)
    .map((x) => x.i);
