"use server";
import { redirect } from "next/navigation";
import { revalidatePath } from "next/cache";
import { api, ApiError } from "@/lib/api";

export type FormState = { error?: string; fields?: string[] };
type Saved = { id: string; status: "PUBLISHED" | "DISPUTED"; message: string };

const str = (f: FormData, k: string) => String(f.get(k) ?? "").trim();
const intOrNull = (f: FormData, k: string) => {
  const v = str(f, k);
  return v === "" ? null : Number.parseInt(v, 10);
};

/** Маягтын өгөгдлийг API руу илгээж (шинэ бол POST, засах бол PUT), амжилттай бол байгууллагын хуудас руу шилжинэ. */
async function submit(form: FormData, kind: "reviews" | "salaries" | "interviews", tab: string, body: unknown): Promise<FormState> {
  const slug = str(form, "slug");
  const editId = str(form, "editId");
  let saved: Saved;
  try {
    saved = await api<Saved>(`/api/companies/${encodeURIComponent(slug)}/${kind}${editId ? `/${editId}` : ""}`, {
      method: editId ? "PUT" : "POST",
      json: body,
    });
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message, fields: e.fields };
    throw e;
  }
  revalidatePath(`/companies/${slug}`);
  redirect(`/companies/${slug}?tab=${tab}&msg=${encodeURIComponent(saved.message)}`);
}

/** UC-04 Байгууллагыг үнэлж тайлбарлах (ба UC-07 засах). */
export async function submitReview(_: FormState, form: FormData): Promise<FormState> {
  const ratings: Record<string, number> = {};
  form.forEach((v, k) => {
    if (k.startsWith("c_") && String(v) !== "") ratings[k.slice(2)] = Number(v);
  });
  return submit(form, "reviews", "reviews", {
    ratings,
    jobTitle: str(form, "jobTitle"),
    employmentStatus: str(form, "employmentStatus") || null,
    pros: str(form, "pros"),
    cons: str(form, "cons"),
    anonymous: str(form, "anonymous") !== "no",
    displayName: str(form, "displayName"),
  });
}

/** UC-05 Цалин, гэрээний нөхцөл оруулах. Үргэлж нэрээ нууцалсан. */
export async function submitSalary(_: FormState, form: FormData): Promise<FormState> {
  const salary = Number(str(form, "monthlySalary").replace(/[\s,]/g, ""));
  return submit(form, "salaries", "salaries", {
    jobCategory: str(form, "jobCategory"),
    experience: str(form, "experience"),
    monthlySalary: Number.isFinite(salary) ? Math.round(salary) : null,
    contractType: str(form, "contractType") || null,
    contractMonths: intOrNull(form, "contractMonths"),
    probationMonths: intOrNull(form, "probationMonths"),
    hasPenaltyClause: str(form, "hasPenaltyClause") === "yes",
    extraDuties: str(form, "extraDuties"),
  });
}

/** UC-06 Ярилцлагын туршлага оруулах. */
export async function submitInterview(_: FormState, form: FormData): Promise<FormState> {
  const difficulty = Number(str(form, "difficulty"));
  return submit(form, "interviews", "interviews", {
    position: str(form, "position"),
    stages: str(form, "stages"),
    questions: str(form, "questions"),
    difficulty: Number.isFinite(difficulty) && difficulty > 0 ? difficulty : null,
    result: str(form, "result") || null,
    anonymous: str(form, "anonymous") !== "no",
    displayName: str(form, "displayName"),
  });
}
