"use server";
import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { api, ApiError } from "@/lib/api";

type Msg = { error?: string; ok?: string };
const str = (f: FormData, k: string) => String(f.get(k) ?? "").trim();

/** Админы хуудас руу мессежтэй буцна. */
const back = (tab: string, msg: string): never => {
  revalidatePath("/admin");
  redirect(`/admin?tab=${tab}&msg=${encodeURIComponent(msg)}`);
};

/** API-г дуудаад амжилттай бол API-ийн мессежийг, алдаа гарвал алдааны мессежийг харуулна. */
async function run(tab: string, fn: () => Promise<string>): Promise<void> {
  let msg: string;
  try {
    msg = await fn();
  } catch (e) {
    if (!(e instanceof ApiError)) throw e;
    msg = e.message;
  }
  back(tab, msg);
}

/** UC-12 Байгууллагын хүсэлтийг зөвшөөрөх / татгалзах. */
export async function decideRequest(form: FormData) {
  await run("requests", async () =>
    (await api<{ message: string }>(`/api/admin/requests/${encodeURIComponent(str(form, "id"))}/decision`, {
      json: { decision: str(form, "decision"), reason: str(form, "reason") },
    })).message,
  );
}

/** UC-13 Маргаантай мэдээллийг нийтлэх, хүчингүй болгох, зохиогчийн эрхийг хаах. */
export async function moderate(form: FormData) {
  const decision = str(form, "decision") === "invalidate" ? "invalid" : str(form, "decision");
  await run("moderation", async () =>
    (await api<{ message: string }>(`/api/admin/moderation/${encodeURIComponent(str(form, "kind"))}/${encodeURIComponent(str(form, "id"))}`, {
      json: { decision },
    })).message,
  );
}

/** UC-16 Хэрэглэгчийн эрх хязгаарлах, сэргээх. */
export async function setBlocked(form: FormData) {
  await run("users", async () => {
    await api(`/api/admin/users/${encodeURIComponent(str(form, "id"))}/block`, { json: { blocked: str(form, "blocked") === "1" } });
    return "Хадгаллаа.";
  });
}

export async function revokeRep(form: FormData) {
  await run("users", async () => {
    await api(`/api/admin/users/${encodeURIComponent(str(form, "id"))}/revoke-rep`, { method: "POST" });
    return "Төлөөлөгчийн эрхийг цуцаллаа.";
  });
}

export async function findUserByPhone(form: FormData) {
  let id: string;
  try {
    id = (await api<{ id: string }>(`/api/admin/users/by-phone?phone=${encodeURIComponent(str(form, "phone"))}`)).id;
  } catch (e) {
    if (e instanceof ApiError) back("users", e.message);
    throw e;
  }
  redirect(`/admin?tab=users&uid=${id}`);
}

/** UC-14 Шалгуурын жин: AHP хос харьцуулалтын матриц. CR < 0.1 үед л хадгалж, бүх оноог дахин тооцно. */
export async function saveCriteria(_: Msg, form: FormData): Promise<Msg> {
  let matrix: number[][];
  try {
    matrix = JSON.parse(str(form, "matrix"));
  } catch {
    return { error: "Матриц буруу байна." };
  }
  try {
    const r = await api<{ cr: number; recalculated: number }>("/api/admin/criteria", { method: "PUT", json: { matrix } });
    revalidatePath("/", "layout");
    return { ok: `Жин хадгалагдаж, ${r.recalculated} байгууллагын оноо дахин тооцогдлоо (CR = ${r.cr.toFixed(4)}).` };
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message };
    throw e;
  }
}

/** Админ байгууллага нэмэх (төлөөлөгчгүйгээр). */
export async function addCompany(_: Msg, form: FormData): Promise<Msg> {
  try {
    const c = await api<{ name: string }>("/api/admin/companies", {
      json: { name: str(form, "name"), industry: str(form, "industry"), location: str(form, "location"), registerNumber: str(form, "registerNumber"), size: str(form, "size") },
    });
    revalidatePath("/admin");
    return { ok: `${c.name} нэмэгдлээ.` };
  } catch (e) {
    if (e instanceof ApiError) return { error: e.message };
    throw e;
  }
}

export async function toggleCompanyActive(form: FormData) {
  await run("companies", async () => {
    const c = await api<{ isActive: boolean }>(`/api/admin/companies/${encodeURIComponent(str(form, "id"))}/toggle-active`, { method: "POST" });
    return c.isActive ? "Компанийг идэвхжүүллээ." : "Компанийг нууллаа.";
  });
}

export async function addBannedWord(form: FormData) {
  await run("words", async () => `"${(await api<{ word: string }>("/api/admin/words", { json: { word: str(form, "word") } })).word}" нэмэгдлээ.`);
}

export async function removeBannedWord(form: FormData) {
  await run("words", async () => {
    await api(`/api/admin/words/${encodeURIComponent(str(form, "id"))}`, { method: "DELETE" });
    return "Устгалаа.";
  });
}
