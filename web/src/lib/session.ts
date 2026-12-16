import "server-only";
import { redirect } from "next/navigation";
import { cache } from "react";
import { api, ApiError, sessionToken } from "./api";
import type { Role, User } from "./types";

/** Нэвтэрсэн хэрэглэгчийг API-аас уншина (эрх хаагдсан, өөрчлөгдсөнийг шууд мэдэхийн тулд). */
export const getCurrentUser = cache(async (): Promise<User | null> => {
  if (!(await sessionToken())) return null;
  try {
    return await api<User>("/api/me/user");
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) return null;
    throw e;
  }
});

export type CurrentUser = User;

/** Хуудсанд: нэвтрээгүй бол нэвтрэх хуудас руу шилжүүлнэ. */
export async function requireUser(next: string): Promise<User> {
  const user = await getCurrentUser();
  if (!user) redirect(`/login?next=${encodeURIComponent(next)}`);
  return user;
}

export async function requireRole(roles: Role[], next: string): Promise<User> {
  const user = await requireUser(next);
  if (!roles.includes(user.role)) redirect("/?error=forbidden");
  return user;
}
