import "server-only";
import { notFound, redirect } from "next/navigation";
import { api, ApiError } from "./api";
import { requireUser } from "./session";
import type { Company, Criterion, Interview, Review, Salary } from "./types";

type Ctx<T> = { company: Company; existing: T | null; thisYear: string | null; displayName: string | null; criteria: Criterion[] };

/**
 * Мэдээлэл оруулах маягтын эхний төлөв (GET /api/companies/{slug}/contribution/{kind}):
 * байгууллага, засах мэдээлэл, энэ жил өмнө нь оруулсан огноо.
 */
async function context<T>(slug: string, kind: "review" | "salary" | "interview", editId?: string) {
  const user = await requireUser(`/companies/${slug}/${kind}${editId ? `?edit=${editId}` : ""}`);
  if (user.isBlocked) redirect("/me?blocked=1");
  try {
    const ctx = await api<Ctx<T>>(`/api/companies/${encodeURIComponent(slug)}/contribution/${kind}${editId ? `?edit=${encodeURIComponent(editId)}` : ""}`);
    return { ...ctx, user };
  } catch (e) {
    if (e instanceof ApiError && (e.status === 404 || e.status === 400)) notFound();
    if (e instanceof ApiError && e.status === 403) redirect("/me?blocked=1");
    throw e;
  }
}

export const reviewContext = (slug: string, editId?: string) => context<Review>(slug, "review", editId);
export const salaryContext = (slug: string, editId?: string) => context<Salary>(slug, "salary", editId);
export const interviewContext = (slug: string, editId?: string) => context<Interview>(slug, "interview", editId);
