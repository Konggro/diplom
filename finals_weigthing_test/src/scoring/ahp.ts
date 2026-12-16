// AHP арга: хосын харьцуулалтын матрицыг шалгах, байгуулах, нэгтгэх,
// дараа нь шалгуурын жин болон нийцлийн харьцааг (CR) тооцоолно.

export type Matrix = number[][];

export interface AhpResult {
  weights: number[];
  lambdaMax: number;
  ci: number;
  cr: number;
  consistent: boolean;
}

// Саатигийн санамсаргүй индекс RI (n = 1..10).
export const RANDOM_INDEX = [0, 0, 0.58, 0.9, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49];
export const CR_THRESHOLD = 0.1;

// Матриц зөв эсэхийг шалгана: квадрат, диагональ нь 1, бүх утга эерэг, a[i][j] * a[j][i] = 1.
// Алдаатай бол алдаа шиднэ.
export function validateMatrix(m: Matrix, tol = 1e-9): void {
  const n = m.length;
  if (n === 0) throw new Error("Матриц хоосон байна");
  for (let i = 0; i < n; i++) {
    if (m[i].length !== n) throw new Error("Матриц квадрат байх ёстой");
    if (Math.abs(m[i][i] - 1) > tol) throw new Error(`Диагональ a[${i}][${i}] нь 1 байх ёстой`);
    for (let j = 0; j < n; j++) {
      if (!(m[i][j] > 0) || !Number.isFinite(m[i][j]))
        throw new Error(`a[${i}][${j}] эерэг тоо байх ёстой`);
      if (Math.abs(m[i][j] * m[j][i] - 1) > tol)
        throw new Error(`a[${i}][${j}] * a[${j}][${i}] нь 1 байх ёстой`);
    }
  }
}

// Шинжээчийн өгсөн n(n-1)/2 хариултаас (дээд гурвалжин, мөр мөрөөр) бүтэн матриц үүсгэнэ.
// Доод хэсгийг урвуу утгаар нь бөглөнө.
export function fromUpperTriangle(n: number, upper: number[]): Matrix {
  if (upper.length !== (n * (n - 1)) / 2) throw new Error("Хариултын тоо буруу байна");
  const m: Matrix = Array.from({ length: n }, () => Array(n).fill(1));
  let k = 0;
  for (let i = 0; i < n; i++) {
    for (let j = i + 1; j < n; j++) {
      m[i][j] = upper[k];
      m[j][i] = 1 / upper[k];
      k++;
    }
  }
  return m;
}

// Хэд хэдэн шинжээчийн матрицыг элемент бүрээр нь геометр дунджаар нэгтгэнэ.
// Геометр дундаж нь урвуу тэгш хэмийн чанарыг алдагдуулдаггүй.
export function aggregateGeometric(matrices: Matrix[]): Matrix {
  if (matrices.length === 0) throw new Error("Матриц өгөөгүй байна");
  matrices.forEach((m) => validateMatrix(m));
  const n = matrices[0].length;
  const K = matrices.length;
  return Array.from({ length: n }, (_, i) =>
    Array.from({ length: n }, (_, j) =>
      Math.pow(matrices.reduce((p, m) => p * m[i][j], 1), 1 / K),
    ),
  );
}

// Жинг зэрэгт итерацийн аргаар олно (хамгийн их хувийн утгын хувийн вектор).
// Дараа нь λmax, CI, CR-г тооцоолно. CR < 0.1 бол матриц нийцтэй.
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
  const ri = RANDOM_INDEX[n - 1] ?? RANDOM_INDEX[RANDOM_INDEX.length - 1];
  const cr = ri === 0 ? 0 : ci / ri;
  return { weights: w, lambdaMax, ci, cr, consistent: cr < CR_THRESHOLD };
}
