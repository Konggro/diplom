"use server";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { api, ApiError, SESSION_COOKIE } from "@/lib/api";

export type LoginState = {
  step: "phone" | "code";
  phone?: string;
  token?: string;
  error?: string;
  devCode?: string;
  next?: string;
};

const safeNext = (n: unknown) => (typeof n === "string" && n.startsWith("/") && !n.startsWith("//") ? n : "/");

/** 1-р алхам: SMS код хүсэх (POST /api/auth/code). Код 5 минут хүчинтэй, нэг дугаарт цагт 5 удаа. */
async function requestCode(next: string, phone: string): Promise<LoginState> {
  try {
    const r = await api<{ phone: string; token: string; devCode: string | null }>("/api/auth/code", { json: { phone }, token: null });
    return { step: "code", phone: r.phone, token: r.token, next, devCode: r.devCode ?? undefined };
  } catch (e) {
    if (e instanceof ApiError) return { step: "phone", phone, next, error: e.message };
    throw e;
  }
}

/** 2-р алхам: кодыг шалгаж (POST /api/auth/verify) JWT-г httpOnly күүкид хадгална. */
async function verifyCode(state: LoginState, code: string): Promise<LoginState> {
  let signed: { accessToken: string; expiresAt: string };
  try {
    signed = await api("/api/auth/verify", { json: { phone: state.phone, code, token: state.token }, token: null });
  } catch (e) {
    if (e instanceof ApiError) return { ...state, error: e.message };
    throw e;
  }
  (await cookies()).set(SESSION_COOKIE, signed.accessToken, {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    expires: new Date(signed.expiresAt),
  });
  redirect(safeNext(state.next));
}

export async function signOutAction() {
  (await cookies()).delete(SESSION_COOKIE);
  redirect("/");
}

export async function loginAction(state: LoginState, form: FormData): Promise<LoginState> {
  const next = safeNext(form.get("next") ?? state.next);
  const intent = form.get("intent");
  if (intent === "back") return { step: "phone", next };
  if (state.step === "code" && intent !== "resend") return verifyCode(state, String(form.get("code") ?? "").trim());
  return requestCode(next, String(form.get("phone") ?? state.phone ?? ""));
}
