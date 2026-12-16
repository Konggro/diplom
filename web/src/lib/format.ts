export const fmtMoney = (n: number | null | undefined) =>
  n == null ? "—" : `${n.toLocaleString("en-US").replace(/,/g, " ")}₮`;

export const fmtScore = (n: number | null | undefined) => (n == null ? "—" : n.toFixed(1));

export const fmtDate = (input: Date | string) => {
  const d = typeof input === "string" ? new Date(input) : input;
  return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, "0")}.${String(d.getDate()).padStart(2, "0")}`;
};

export const plural = (n: number, word: string) => `${n} ${word}`;

export const daysSince = (d: Date | string) => Math.floor((Date.now() - new Date(d).getTime()) / 86400000);
