// Статистикийн туслах функцууд: хугацааны жин, Bayes дундаж, Wilson-ы доод хязгаар, eNPS.

export interface WeightedValue {
  value: number;
  weight: number;
}

// Сэтгэгдлийн жин 24 сар тутам хоёр дахин буурна.
export const HALF_LIFE_MONTHS = 24;

// Хуучин сэтгэгдэл бага жинтэй: 0 сард 1, 24 сард 0.5, 48 сард 0.25.
export const timeWeight = (ageMonths: number, halfLife = HALF_LIFE_MONTHS): number =>
  Math.pow(0.5, Math.max(ageMonths, 0) / halfLife);

// Жинлэсэн дунджийг сайтын дундаж (prior) руу татна.
// Сайтын дунджийг m ширхэг нэмэлт сэтгэгдэл гэж үзнэ. Сэтгэгдэл цөөн бол сайтын дундаж руу ойр байна.
export function bayesianMean(items: WeightedValue[], prior: number, m = 5): number {
  const sw = items.reduce((s, x) => s + x.weight, 0);
  const swx = items.reduce((s, x) => s + x.weight * x.value, 0);
  return (swx + m * prior) / (sw + m);
}

// Тийм/үгүй асуултын хувийн Wilson интервалын доод хязгаар (z = 1.96 буюу 95%).
// 2-оос 2 "тийм" нь 100-аас 95 "тийм"-ээс доогуур гарна, учир нь цөөн хариулт найдвар багатай.
export function wilsonLowerBound(positive: number, total: number, z = 1.96): number {
  if (total === 0) return 0;
  const p = positive / total;
  const z2 = z * z;
  const centre = p + z2 / (2 * total);
  const margin = z * Math.sqrt((p * (1 - p)) / total + z2 / (4 * total * total));
  return (centre - margin) / (1 + z2 / total);
}

// Ажилтны цэвэр дэмжлэгийн оноо (eNPS), 0–10 хариултаас:
// дэмжигчийн хувь (9–10) хасах шүүмжлэгчийн хувь (0–6).
export function eNps(scores: number[]): number {
  if (scores.length === 0) return 0;
  const promoters = scores.filter((s) => s >= 9).length;
  const detractors = scores.filter((s) => s <= 6).length;
  return ((promoters - detractors) / scores.length) * 100;
}
