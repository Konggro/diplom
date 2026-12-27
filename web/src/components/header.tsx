import Link from "next/link";
import { getCurrentUser } from "@/lib/session";
import { SITE_NAME } from "@/lib/constants";
import { signOutAction } from "@/app/actions/auth";

export function SearchIcon({ className = "h-4 w-4" }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden>
      <circle cx="9" cy="9" r="6" />
      <path d="m14 14 4 4" strokeLinecap="round" />
    </svg>
  );
}

export function Logo() {
  return (
    <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-accent text-white" aria-hidden>
      <svg viewBox="0 0 20 20" className="h-4.5 w-4.5" fill="currentColor">
        <path d="M10 1.8l2.5 5.2 5.7.7-4.2 3.9 1.1 5.6L10 14.4l-5.1 2.8 1.1-5.6-4.2-3.9 5.7-.7z" />
      </svg>
    </span>
  );
}

const navLink = "rounded-lg px-3 py-1.5 text-[15px] font-medium text-[#374151] no-underline hover:bg-soft hover:text-ink hover:no-underline";

export async function Header() {
  const user = await getCurrentUser();
  return (
    <header className="sticky top-0 z-30 border-b border-line/80 bg-white/85 backdrop-blur-md">
      <div className="container-page flex flex-wrap items-center gap-x-3 gap-y-2 py-3 sm:gap-x-4">
        <Link href="/" className="flex items-center gap-2 text-[15px] font-bold sm:text-[16px] tracking-tight text-ink no-underline hover:no-underline">
          <Logo /> {SITE_NAME}
        </Link>
        <form action="/companies" className="relative order-last w-full min-w-0 sm:order-none sm:w-auto sm:max-w-sm sm:flex-1">
          <span className="pointer-events-none absolute inset-y-0 left-3 flex items-center text-muted">
            <SearchIcon />
          </span>
          <input
            name="q"
            type="search"
            placeholder="Компани хайх…"
            aria-label="Компани хайх"
            className="input rounded-full border-transparent bg-soft py-2 pl-9 focus:bg-white"
          />
        </form>
        <nav className="ml-auto flex flex-wrap items-center gap-1">
          <Link href="/companies" className={`${navLink} hidden sm:inline`}>Компаниуд</Link>
          <Link href="/compare" className={`${navLink} hidden sm:inline`}>Харьцуулах</Link>
          <Link href="/add" className="btn btn-primary btn-sm ml-1" aria-label="Нэмэх">+<span className="hidden sm:inline"> Нэмэх</span></Link>
          {user ? (
            <details className="relative ml-1">
              <summary className="flex cursor-pointer list-none items-center gap-2 rounded-full py-1 pr-2 pl-1 hover:bg-soft">
                <span className="inline-flex h-7 w-7 items-center justify-center rounded-full bg-accent-soft text-xs font-bold text-accent-dark">
                  <svg viewBox="0 0 20 20" className="h-4 w-4" fill="currentColor" aria-hidden><circle cx="10" cy="7" r="3.5" /><path d="M3.5 17c.8-3.3 3.4-5 6.5-5s5.7 1.7 6.5 5z" /></svg>
                </span>
                <span className="text-sm font-semibold whitespace-nowrap">Миний бүртгэл</span>
                <span className="text-xs text-muted">▾</span>
              </summary>
              <div className="absolute right-0 z-10 mt-2 flex w-56 flex-col overflow-hidden rounded-xl border border-line bg-white p-1 text-[15px]" style={{ boxShadow: "var(--shadow-pop)" }}>
                <Link href="/me" className="rounded-lg px-3 py-2 text-ink no-underline hover:bg-soft hover:no-underline">Миний мэдээлэл</Link>
                {user.role === "COMPANY_REP" && (
                  <Link href="/business" className="rounded-lg px-3 py-2 text-ink no-underline hover:bg-soft hover:no-underline">Компанийн самбар</Link>
                )}
                {user.role === "ADMIN" && (
                  <Link href="/admin" className="rounded-lg px-3 py-2 text-ink no-underline hover:bg-soft hover:no-underline">Админ</Link>
                )}
                <form action={signOutAction} className="mt-1 border-t border-line pt-1">
                  <button className="w-full cursor-pointer rounded-lg px-3 py-2 text-left text-danger hover:bg-danger-soft">Гарах</button>
                </form>
              </div>
            </details>
          ) : (
            <Link href="/login" className={`${navLink} font-semibold text-accent`}>Нэвтрэх</Link>
          )}
        </nav>
      </div>
    </header>
  );
}

export function Footer() {
  return (
    <footer className="mt-16 border-t border-line bg-white">
      <div className="container-page flex flex-col gap-4 py-8 text-sm text-muted sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-2 font-semibold text-ink">
          <Logo /> {SITE_NAME}
          <span className="font-normal text-muted">© {new Date().getFullYear()}</span>
        </div>
        <div className="flex flex-wrap gap-x-5 gap-y-2">
          <Link href="/help" className="text-muted hover:text-ink">Оноо хэрхэн тооцогддог вэ</Link>
          <Link href="/help#rules" className="text-muted hover:text-ink">Нийтлэх дүрэм</Link>
          <Link href="/help#privacy" className="text-muted hover:text-ink">Нууцлал</Link>
          <Link href="/business/register" className="text-muted hover:text-ink">Компанийн төлөөлөгч үү?</Link>
        </div>
      </div>
    </footer>
  );
}
