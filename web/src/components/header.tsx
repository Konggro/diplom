import Link from "next/link";
import { getCurrentUser } from "@/lib/session";
import { SITE_NAME } from "@/lib/constants";
import { signOutAction } from "@/app/actions/auth";

export async function Header() {
  const user = await getCurrentUser();
  return (
    <header className="border-b border-line bg-white">
      <div className="container-page flex flex-wrap items-center gap-x-5 gap-y-2 py-3">
        <Link href="/" className="text-[17px] font-bold text-ink no-underline hover:no-underline">
          <span className="text-accent">■</span> {SITE_NAME}
        </Link>
        <form action="/companies" className="order-last flex w-full min-w-0 sm:order-none sm:w-auto sm:flex-1">
          <input
            name="q"
            type="search"
            placeholder="Компанийн нэрээр хайх"
            aria-label="Компани хайх"
            className="input rounded-r-none"
          />
          <button className="btn btn-primary rounded-l-none" type="submit">
            Хайх
          </button>
        </form>
        <nav className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[15px]">
          <Link href="/companies" className="text-ink">Компаниуд</Link>
          <Link href="/compare" className="hidden text-ink sm:inline">Харьцуулах</Link>
          <Link href="/add" className="btn btn-primary btn-sm">+ Нэмэх</Link>
          {user ? (
            <details className="relative">
              <summary className="cursor-pointer list-none whitespace-nowrap font-semibold text-ink">
                Миний бүртгэл ▾
              </summary>
              <div className="box absolute right-0 z-10 mt-2 flex w-52 flex-col py-1 text-[15px]">
                <Link href="/me" className="px-3 py-1.5 text-ink hover:bg-soft">Миний мэдээлэл</Link>
                {user.role === "COMPANY_REP" && (
                  <Link href="/business" className="px-3 py-1.5 text-ink hover:bg-soft">Компанийн самбар</Link>
                )}
                {user.role === "ADMIN" && (
                  <Link href="/admin" className="px-3 py-1.5 text-ink hover:bg-soft">Админ</Link>
                )}
                <form action={signOutAction} className="border-t border-line">
                  <button className="w-full cursor-pointer px-3 py-1.5 text-left hover:bg-soft">Гарах</button>
                </form>
              </div>
            </details>
          ) : (
            <Link href="/login" className="font-semibold">Нэвтрэх</Link>
          )}
        </nav>
      </div>
    </header>
  );
}

export function Footer() {
  return (
    <footer className="mt-12 border-t border-line bg-soft">
      <div className="container-page flex flex-wrap gap-x-6 gap-y-2 py-6 text-sm text-muted">
        <span>© {new Date().getFullYear()} {SITE_NAME}</span>
        <Link href="/help">Тусламж: оноо хэрхэн тооцогддог вэ</Link>
        <Link href="/help#rules">Нийтлэх дүрэм</Link>
        <Link href="/help#privacy">Нууцлал</Link>
        <Link href="/business/register">Компанийн төлөөлөгч үү? Бүртгүүлэх</Link>
      </div>
    </footer>
  );
}
