import { redirect } from "next/navigation";
import { getCurrentUser } from "@/lib/session";
import { LoginForm } from "./login-form";

export const metadata = { title: "Нэвтрэх" };

export default async function LoginPage({ searchParams }: { searchParams: Promise<{ next?: string }> }) {
  const { next } = await searchParams;
  const target = next && next.startsWith("/") && !next.startsWith("//") ? next : "/";
  if (await getCurrentUser()) redirect(target);
  return (
    <div className="mx-auto max-w-sm py-6">
      <h1 className="mb-1">Нэвтрэх</h1>
      <p className="hint mb-5">
        Мэдээлэл оруулахын тулд утасны дугаараар нэвтэрнэ. Бид таны дугаарыг ил хадгалахгүй, зөвхөн
        шифрлэсэн хэшийг хадгална. Таны үнэлгээ бүртгэлтэй тань шууд холбогдохгүй.
      </p>
      <div className="box p-5">
        <LoginForm next={target} />
      </div>
    </div>
  );
}
