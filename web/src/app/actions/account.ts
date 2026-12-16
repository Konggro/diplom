"use server";
import { cookies } from "next/headers";
import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { api, ApiError, SESSION_COOKIE } from "@/lib/api";

const str = (f: FormData, k: string) => String(f.get(k) ?? "").trim();
const entryPath = (form: FormData) => `/api/me/entries/${encodeURIComponent(str(form, "kind"))}/${encodeURIComponent(str(form, "id"))}`;

/** UC-07: өөрийн оруулсан мэдээллийг устгах (DELETE /api/me/entries/{kind}/{id}). */
export async function deleteEntry(form: FormData) {
  await api(entryPath(form), { method: "DELETE" });
  revalidatePath("/me");
  redirect("/me?msg=deleted");
}

/** UC-07 3б: нэрээ нууцлах эсэхийг өөрчлөх. */
export async function toggleAnonymity(form: FormData) {
  try {
    await api(`${entryPath(form)}/anonymity`, { method: "POST" });
  } catch (e) {
    if (e instanceof ApiError && e.fields.includes("displayName")) redirect("/me?msg=need-name");
    throw e;
  }
  revalidatePath("/me");
  redirect("/me?msg=saved");
}

export async function updateDisplayName(_: { error?: string; ok?: string }, form: FormData) {
  try {
    await api("/api/me", { method: "PATCH", json: { displayName: str(form, "displayName") } });
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message };
    throw e;
  }
  revalidatePath("/me");
  return { ok: "Хадгалагдлаа. Өмнө нь нийтэлсэн мэдээлэлд хуучин нэр хэвээр үлдэнэ." };
}

export type DeleteState = { step: "phone" | "code"; token?: string; error?: string; devCode?: string };

/** UC-08 Бүртгэл устгах: утасны дугаараа дахин оруулж, SMS кодоор баталгаажуулна. */
export async function deleteAccount(state: DeleteState, form: FormData): Promise<DeleteState> {
  try {
    if (state.step === "phone") {
      const r = await api<{ token: string; devCode: string | null }>("/api/me/delete/code", { json: { phone: str(form, "phone") } });
      return { step: "code", token: r.token, devCode: r.devCode ?? undefined };
    }
    await api("/api/me/delete/confirm", { json: { code: str(form, "code"), token: state.token } });
  } catch (e) {
    if (e instanceof ApiError) return { ...state, error: e.message };
    throw e;
  }
  (await cookies()).delete(SESSION_COOKIE);
  redirect("/?deleted=1");
}
