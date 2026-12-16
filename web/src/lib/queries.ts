import "server-only";
import { api } from "./api";
import type { Company } from "./types";

export interface SearchFilters {
  q?: string;
  industry?: string;
  location?: string;
  minScore?: number;
  sort?: "score" | "reviews" | "name";
}

/** UC-01: идэвхтэй байгууллагуудыг нэр, салбар, байршил, оноогоор хайж шүүнэ (GET /api/companies). */
export async function searchCompanies(f: SearchFilters, limit = 50): Promise<Company[]> {
  const p = new URLSearchParams();
  if (f.q) p.set("q", f.q);
  if (f.industry) p.set("industry", f.industry);
  if (f.location) p.set("location", f.location);
  if (f.minScore) p.set("minScore", String(f.minScore));
  p.set("sort", f.sort ?? "score");
  p.set("limit", String(limit));
  return api<Company[]>(`/api/companies?${p}`, { token: null });
}

export type CompanyRow = Company;
