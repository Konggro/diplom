// Үнэлгээний долоон шалгуур (Ш1–Ш7), 1–5 одны хуваарь болон анхдагч жин.
// Бүх шалгуур "их байх тусам сайн" төрлийнх.

export const CRITERIA = [
  "payLevel", // Ш1 Цалингийн түвшин
  "payOnTime", // Ш2 Цалин цагтаа олгох
  "contractFairness", // Ш3 Гэрээний шударга байдал
  "hoursWorkload", // Ш4 Ажлын цаг, ачаалал
  "respectManagement", // Ш5 Удирдлагын хүндэтгэл
  "growth", // Ш6 Хөгжих боломж
  "safety", // Ш7 Хөдөлмөрийн аюулгүй байдал
] as const;

export type Criterion = (typeof CRITERIA)[number];
export type Ratings = Record<Criterion, number>;

export const RATING_MIN = 1;
export const RATING_MAX = 5;

// Компани дор хаяж ийм тооны сэтгэгдэлтэй болсны дараа л оноог нь харуулна.
export const MIN_REVIEWS_TO_SHOW = 5;

// AHP судалгааны бодит үр дүн гартал түр ашиглах жин (Хүснэгт 4.2).
export const DEFAULT_WEIGHTS: Ratings = {
  payLevel: 0.2,
  payOnTime: 0.15,
  contractFairness: 0.15,
  hoursWorkload: 0.15,
  respectManagement: 0.15,
  growth: 0.1,
  safety: 0.1,
};

// Шалгуурын объектыг CRITERIA-ийн дарааллаар массив болгоно.
export const toVector = (r: Ratings): number[] => CRITERIA.map((c) => r[c]);

// Массивыг буцаад шалгуурын объект болгоно.
export const fromVector = (v: number[]): Ratings =>
  Object.fromEntries(CRITERIA.map((c, i) => [c, v[i]])) as Ratings;
