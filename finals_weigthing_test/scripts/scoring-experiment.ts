// Дипломын 4-р бүлгийн туршилт: Хүснэгт 4.5–4.10-ийн бүх тоог хэвлэнэ.
// Ажиллуулах: npm run experiment

import { aggregateGeometric, ahp, fromUpperTriangle } from "../src/scoring/ahp.ts";
import { CRITERIA, DEFAULT_WEIGHTS, fromVector, type Ratings } from "../src/scoring/criteria.ts";
import { scoreCompany, type ReviewInput } from "../src/scoring/company-score.ts";
import { classicTopsis, fixedTopsis, rank } from "../src/scoring/topsis.ts";
import { COMPANIES, EXPERT_ANSWERS } from "./experiment-data.ts";

const f = (x: number, d = 3) => x.toFixed(d);
const LABELS = CRITERIA.map((_, i) => `Ш${i + 1}`);

// ---- Rank reversal-ийн жишээ (Хүснэгт 4.5) ----
console.log("\n=== Эрэмбэ солигдох жишээ: A=(3,2), B=(5,1), дараа нь C=(2,5) нэмнэ; жин (0.5, 0.5) ===");
const w2 = [0.5, 0.5];
const A = [3, 2];
const B = [5, 1];
const C = [2, 5];
const ab = classicTopsis([A, B], w2);
const abc = classicTopsis([A, B, C], w2);
const fixed = [A, B, C].map((x) => fixedTopsis(x, w2));
const order = (s: number[], names: string[]) => rank(s).map((i) => names[i]).join(" > ");
console.log(`Сонгодог {A,B}     A=${f(ab[0])} B=${f(ab[1])}            ${order(ab, ["A", "B"])}`);
console.log(`Сонгодог {A,B,C}   A=${f(abc[0])} B=${f(abc[1])} C=${f(abc[2])}  ${order(abc, ["A", "B", "C"])}`);
console.log(`Тогтмол идеал      A=${f(fixed[0])} B=${f(fixed[1])} C=${f(fixed[2])}  ${order(fixed, ["A", "B", "C"])}`);

// ---- Шинжээч тус бүрийн AHP жин (Хүснэгт 4.7) ----
console.log("\n=== Шинжээч тус бүрийн AHP жин ===");
console.log(["Шинжээч", ...LABELS, "λmax", "CR"].join("\t"));
const matrices = EXPERT_ANSWERS.map((a) => fromUpperTriangle(7, a));
matrices.forEach((m, e) => {
  const r = ahp(m);
  console.log([`Э${e + 1}`, ...r.weights.map((x) => f(x)), f(r.lambdaMax), f(r.cr)].join("\t"));
});

// ---- Нэгтгэсэн матриц (Хүснэгт 4.8) ----
console.log("\n=== Геометр дунджаар нэгтгэсэн матриц ба жин ===");
const group = aggregateGeometric(matrices);
const g = ahp(group);
console.log(["", ...LABELS, "Жин"].join("\t"));
group.forEach((row, i) =>
  console.log([LABELS[i], ...row.map((x) => f(x, 2)), f(g.weights[i])].join("\t")),
);
console.log(`λmax=${f(g.lambdaMax)}  CI=${f(g.ci, 4)}  CR=${f(g.cr, 4)}  нийцтэй=${g.consistent ? "тийм" : "үгүй"}`);
const AHP_WEIGHTS = fromVector(g.weights);

// ---- Сайтын дундаж (Bayes дунджийн prior) ----
const all: ReviewInput[] = Object.values(COMPANIES).flat();
const siteMeans = fromVector(
  CRITERIA.map((c) => all.reduce((s, r) => s + r.ratings[c], 0) / all.length),
);
console.log(`\n=== Сайтын дундаж (${all.length} сэтгэгдэл) ===`);
console.log(CRITERIA.map((c) => f(siteMeans[c], 2)).join("  "));

// ---- AHP жингээр тооцсон компаниудын оноо (Хүснэгт 4.9) ----
// Энгийн дундаж: жингүй, тэгшитгэлгүй бүх үнэлгээний дундаж (харьцуулах зорилготой).
const simpleMean = (rs: ReviewInput[]) =>
  rs.reduce((s, r) => s + CRITERIA.reduce((t, c) => t + r.ratings[c], 0), 0) /
  (rs.length * CRITERIA.length);

console.log("\n=== Компаниудын оноо (AHP жин) ===");
console.log(["Комп.", "Сэтг.", "Энгийн", ...LABELS, "C", "Од", "Харуулах"].join("\t"));
for (const [name, reviews] of Object.entries(COMPANIES)) {
  const s = scoreCompany(reviews, siteMeans, AHP_WEIGHTS);
  console.log(
    [
      name,
      reviews.length,
      f(simpleMean(reviews), 2),
      ...CRITERIA.map((c) => f(s.smoothed[c], 2)),
      f(s.closeness),
      f(s.stars, 2),
      s.visible ? "Тийм" : "Үгүй",
    ].join("\t"),
  );
}

// ---- Жингийн мэдрэмжийн шинжилгээ (Хүснэгт 4.10) ----
console.log("\n=== Өөр жингээр гарсан од ба эрэмбэ ===");
const equal = fromVector(Array(7).fill(1 / 7));
const names = Object.keys(COMPANIES);
const variants: [string, Ratings][] = [
  ["Тэнцүү", equal],
  ["Анхдагч", DEFAULT_WEIGHTS],
  ["AHP", AHP_WEIGHTS],
];
console.log(["Жин", ...names, "Эрэмбэ"].join("\t"));
for (const [label, w] of variants) {
  const stars = names.map((n) => scoreCompany(COMPANIES[n], siteMeans, w).stars);
  console.log([label, ...stars.map((x) => f(x, 2)), order(stars, names)].join("\t"));
}

// ---- Гүйцэтгэлийн хурд (компьютерээс хамаарч өөр гарна) ----
console.log("\n=== Гүйцэтгэлийн хурд ===");
let seed = 42; // давтагдах санамсаргүй тоо
const rand = () => ((seed = (seed * 1103515245 + 12345) % 2 ** 31) / 2 ** 31);
const big = Array.from({ length: 1000 }, () =>
  Array.from({ length: 50 }, () => ({
    ageMonths: Math.floor(rand() * 60),
    ratings: fromVector(CRITERIA.map(() => 1 + Math.floor(rand() * 5))),
  })),
);
let t0 = performance.now();
for (const reviews of big) scoreCompany(reviews, siteMeans, AHP_WEIGHTS);
console.log(`1000 компани x 50 сэтгэгдэл: ${f(performance.now() - t0, 1)} мс`);
t0 = performance.now();
for (let i = 0; i < 1000; i++) ahp(group);
console.log(`7x7 матрицаас AHP жинг 1000 удаа: ${f(performance.now() - t0, 1)} мс`);
console.log(`Node.js ${process.versions.node}\n`);
