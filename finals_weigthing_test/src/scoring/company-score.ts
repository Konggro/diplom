// Бүрэн дамжлага: нэг компанийн сэтгэгдлүүд -> хугацааны жин -> Bayes дундаж -> тогтмол TOPSIS -> од.

import { CRITERIA, MIN_REVIEWS_TO_SHOW, toVector, type Ratings } from "./criteria.ts";
import { bayesianMean, timeWeight } from "./stats.ts";
import { fixedTopsis, toStars } from "./topsis.ts";

export interface ReviewInput {
  ratings: Ratings;
  ageMonths: number; // сэтгэгдэл бичигдсэнээс хойш өнгөрсөн сар
}

export interface CompanyScore {
  reviewCount: number;
  visible: boolean; // false бол сайтад "Сэтгэгдэл хангалтгүй" гэж харуулна
  smoothed: Ratings; // шалгуур бүрийн тэгшитгэсэн дундаж
  closeness: number; // TOPSIS-ийн ойролцоо байдлын коэффициент, 0..1
  stars: number; // хэрэглэгчид харуулах од, 1..5
}

export function scoreCompany(
  reviews: ReviewInput[],
  siteMeans: Ratings,
  weights: Ratings,
  m = 5,
): CompanyScore {
  // 1. Сэтгэгдэл бүрийн хугацааны жин
  const tw = reviews.map((r) => timeWeight(r.ageMonths));
  // 2. Шалгуур бүрийн Bayes дундаж
  const smoothed = Object.fromEntries(
    CRITERIA.map((c) => [
      c,
      bayesianMean(
        reviews.map((r, i) => ({ value: r.ratings[c], weight: tw[i] })),
        siteMeans[c],
        m,
      ),
    ]),
  ) as Ratings;
  // 3. Тогтмол идеал цэгтэй TOPSIS, 4. од руу хөрвүүлэх
  const closeness = fixedTopsis(toVector(smoothed), toVector(weights));
  return {
    reviewCount: reviews.length,
    visible: reviews.length >= MIN_REVIEWS_TO_SHOW,
    smoothed,
    closeness,
    stars: toStars(closeness),
  };
}
