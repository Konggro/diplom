import "server-only";
import { cookies } from "next/headers";

/** Spring Boot REST API-ийн хаяг. */
export const API_URL = (process.env.API_URL ?? "http://localhost:8080").replace(/\/$/, "");
/** JWT-г хадгалах httpOnly күүки. */
export const SESSION_COOKIE = "session";

/** API-аас ирсэн алдаа: монгол хэлээрх мессеж, HTTP төлөв, алдаатай талбарууд. */
export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
    public fields: string[] = [],
  ) {
    super(message);
  }
}

type Init = { method?: string; json?: unknown; form?: FormData; token?: string | null };

export async function sessionToken() {
  return (await cookies()).get(SESSION_COOKIE)?.value ?? null;
}

/**
 * REST API-г дуудна. Нэвтэрсэн бол күүки дэх JWT-г Authorization: Bearer толгойгоор дамжуулна.
 * 2xx бус хариуг ApiError болгон шиднэ.
 */
export async function api<T = unknown>(path: string, init: Init = {}): Promise<T> {
  const token = init.token === undefined ? await sessionToken() : init.token;
  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  let body: BodyInit | undefined;
  if (init.form) body = init.form;
  else if (init.json !== undefined) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(init.json);
  }
  let res: Response;
  try {
    res = await fetch(`${API_URL}${path}`, { method: init.method ?? (body ? "POST" : "GET"), headers, body, cache: "no-store" });
  } catch {
    throw new ApiError(503, "Сервертэй холбогдож чадсангүй. Түр хүлээгээд дахин оролдоно уу.");
  }
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  const data = text ? JSON.parse(text) : undefined;
  if (!res.ok) {
    const msg = data?.error ?? (res.status === 401 ? "Эхлээд нэвтэрнэ үү." : res.status === 403 ? "Энэ үйлдлийг хийх эрхгүй байна." : "Алдаа гарлаа.");
    throw new ApiError(res.status, msg, data?.fields ?? []);
  }
  return data as T;
}

/** 404 бол null буцаана (хуудсанд notFound() дуудахад). */
export async function apiOrNull<T>(path: string): Promise<T | null> {
  try {
    return await api<T>(path);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) return null;
    throw e;
  }
}
