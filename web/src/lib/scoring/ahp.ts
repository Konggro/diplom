export type Matrix = number[][];
// Саатигийн санамсаргүй индекс RI, n = 1..10
export const RANDOM_INDEX = [0, 0, 0.58, 0.9, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49];
export const CR_THRESHOLD = 0.1;

export interface AhpResult {
  weights: number[];
  lambdaMax: number;
  ci: number;
  cr: number;
  consistent: boolean;
}

// Матриц квадрат, диагональ 1, эерэг, урвуу тэгш хэмтэй эсэхийг шалгана
export function validateMatrix(m: Matrix): void {
  const n = m.length;
  m.forEach((row, i) => {
    if (row.length !== n) throw new Error("Matrix must be square");
    if (Math.abs(row[i] - 1) > 1e-9) throw new Error("Diagonal must be 1");
    row.forEach((v, j) => {
      if (!(v > 0)) throw new Error("Elements must be positive");
      if (Math.abs(v * m[j][i] - 1) > 1e-6) throw new Error("Matrix must be reciprocal");
    });
  });
}

// Судалгааны дунджаас a_ij = m_i / m_j матриц байгуулна
export const fromMeans = (means: number[]): Matrix =>
  means.map((mi) => means.map((mj) => mi / mj));

// Хамгийн их хувийн утгын хувийн векторыг зэрэгт итерацийн аргаар олно
export function ahp(m: Matrix, maxIter = 1000, tol = 1e-12): AhpResult {
  validateMatrix(m);
  const n = m.length;
  let w = Array(n).fill(1 / n);
  for (let iter = 0; iter < maxIter; iter++) {
    const next = m.map((row) => row.reduce((s, v, j) => s + v * w[j], 0));
    const sum = next.reduce((a, b) => a + b, 0);
    const normed = next.map((v) => v / sum);
    const diff = normed.reduce((d, v, i) => Math.max(d, Math.abs(v - w[i])), 0);
    w = normed;
    if (diff < tol) break;
  }
  const mw = m.map((row) => row.reduce((s, v, j) => s + v * w[j], 0));
  const lambdaMax = mw.reduce((s, v, i) => s + v / w[i], 0) / n;
  const ci = n > 2 ? (lambdaMax - n) / (n - 1) : 0;
  const ri = RANDOM_INDEX[n - 1];
  const cr = ri === 0 ? 0 : Math.max(ci / ri, 0);
  return { weights: w, lambdaMax, ci, cr, consistent: cr < CR_THRESHOLD };
}
