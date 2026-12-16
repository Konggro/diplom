"use server";
import { revalidatePath } from "next/cache";
import { api, ApiError } from "@/lib/api";

const str = (f: FormData, k: string) => String(f.get(k) ?? "").trim();

export type RegisterState = {
  step: "form" | "code" | "done";
  requestId?: string;
  token?: string;
  email?: string;
  error?: string;
  devCode?: string;
};

const REGISTER_FIELDS = ["companyId", "companyName", "registerNumber", "industry", "location", "website", "officialEmail", "registryIssuedAt", "authDocType"];

/** UC-09 Байгууллага бүртгүүлэх хүсэлт: баримтыг multipart хэлбэрээр API руу дамжуулна. */
export async function registerCompany(state: RegisterState, form: FormData): Promise<RegisterState> {
  try {
    if (state.step === "code") {
      await api(`/api/business/requests/${state.requestId}/verify`, { json: { code: str(form, "code"), token: state.token } });
      revalidatePath("/business/register");
      return { step: "done" };
    }
    const body = new FormData();
    for (const k of REGISTER_FIELDS) body.set(k, str(form, k));
    for (const k of ["registryDoc", "authDoc"]) {
      const f = form.get(k);
      if (f instanceof File && f.size > 0) body.set(k, f, f.name);
    }
    const r = await api<{ requestId: string; token: string; email: string; devCode: string | null }>("/api/business/requests", { form: body });
    return { step: "code", requestId: r.requestId, token: r.token, email: r.email, devCode: r.devCode ?? undefined };
  } catch (e) {
    if (e instanceof ApiError) return { ...state, error: e.message };
    throw e;
  }
}

/** UC-10 Байгууллагын мэдээлэл засах: тайлбар, лого, вэб хаяг. */
export async function updateCompanyInfo(_: { error?: string; ok?: string }, form: FormData) {
  const body = new FormData();
  body.set("description", str(form, "description"));
  body.set("website", str(form, "website"));
  const logo = form.get("logo");
  if (logo instanceof File && logo.size > 0) body.set("logo", logo, logo.name);
  try {
    const c = await api<{ slug: string }>("/api/business/company", { method: "PUT", form: body });
    revalidatePath(`/companies/${c.slug}`);
    revalidatePath("/business");
    return { ok: "Мэдээлэл шинэчлэгдлээ." };
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message };
    throw e;
  }
}

/** UC-11 Үнэлгээнд хариу бичих (засах, устгах). Хариу олон нийтэд нээлттэй. */
export async function saveResponse(_: { error?: string; ok?: string }, form: FormData) {
  const path = `/api/business/reviews/${encodeURIComponent(str(form, "reviewId"))}/response`;
  try {
    if (str(form, "intent") === "delete") {
      await api(path, { method: "DELETE" });
      revalidatePath("/business");
      return { ok: "Хариу устгагдлаа." };
    }
    await api(path, { method: "PUT", json: { body: str(form, "body") } });
    revalidatePath("/business");
    return { ok: "Хариу нийтлэгдлээ." };
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message };
    throw e;
  }
}
