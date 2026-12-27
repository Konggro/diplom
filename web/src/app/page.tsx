import Link from "next/link";
import { api } from "@/lib/api";
import type { Company } from "@/lib/types";
import { CompanyRow } from "@/components/company-row";
import { CompareBar } from "@/components/compare";
import { ScoreBadge, Stars } from "@/components/ui";
import { fmtDate } from "@/lib/format";
import { INDUSTRIES } from "@/lib/constants";
import { SearchIcon } from "@/components/header";

export default async function Home({ searchParams }: { searchParams: Promise<{ error?: string }> }) {
  const { error } = await searchParams;
  const home = await api<{
    top: Company[];
    latest: { companyName: string; companySlug: string; average: number; jobTitle: string; pros: string; createdAt: string }[];
    companyCount: number;
    reviewCount: number;
    salaryCount: number;
  }>("/api/companies/home", { token: null });
  const { top, latest } = home;
  const totals = [home.companyCount, home.reviewCount, home.salaryCount];

  return (
    <div className="space-y-10">
      {error === "forbidden" && <p className="notice notice-error">Энэ хуудсыг үзэх эрхгүй байна.</p>}
      <section className="relative overflow-hidden rounded-3xl border border-line bg-white px-5 py-8 sm:px-10 sm:py-12" style={{ boxShadow: "var(--shadow-card)" }}>
        <div aria-hidden className="pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full bg-accent-soft blur-3xl" />
        <div className="relative grid items-center gap-10 lg:grid-cols-[1fr_20rem]">
        <div className="min-w-0 max-w-2xl">
          <span className="tag tag-ok mb-4">Нэрээ нууцалсан · Баталгаажсан ажилтнууд</span>
          <h1 className="text-[34px] sm:text-[42px]">Ажил олгогчийн тухай <span className="text-accent">үнэн мэдээлэл</span></h1>
          <p className="mt-3 text-[17px] text-muted">Ажилтнуудын бодит үнэлгээ, цалин, ярилцлагын туршлагыг уншаад дараагийн ажлаа зөв сонго.</p>
          <form action="/companies" className="mt-6 flex max-w-xl gap-2 rounded-2xl border border-line bg-white p-1.5" style={{ boxShadow: "var(--shadow-pop)" }}>
            <span className="flex items-center pl-3 text-muted"><SearchIcon className="h-5 w-5" /></span>
            <input name="q" type="search" placeholder="Компанийн нэр" aria-label="Компанийн нэр" className="min-w-0 flex-1 bg-transparent px-1 text-base outline-none" />
            <button className="btn btn-primary px-4 sm:px-6">Хайх</button>
          </form>
          <div className="mt-4 flex flex-wrap gap-2">
            {INDUSTRIES.slice(0, 8).map((i) => (
              <Link key={i} href={`/companies?industry=${encodeURIComponent(i)}`} className="chip">
                {i}
              </Link>
            ))}
          </div>
          <dl className="mt-8 grid max-w-xl grid-cols-3 gap-4 border-t border-line pt-6">
            {[["компани", totals[0]], ["үнэлгээ", totals[1]], ["цалингийн мэдээлэл", totals[2]]].map(([label, n]) => (
              <div key={label as string}>
                <dt className="text-sm text-muted">{label}</dt>
                <dd className="text-2xl font-bold tracking-tight tabular-nums">{n}</dd>
              </div>
            ))}
          </dl>
          </div>
        <div className="hidden rounded-2xl border border-line bg-[#fafbfc] p-4 lg:block">
          <div className="mb-3 text-sm font-semibold text-muted">Шилдэг ажил олгогчид</div>
          <ol className="space-y-2">
            {top.slice(0, 4).map((c, k) => (
              <li key={c.id}>
                <Link href={`/companies/${c.slug}`} className="flex items-center gap-3 rounded-xl bg-white p-2.5 text-ink no-underline transition hover:-translate-y-0.5 hover:no-underline" style={{ boxShadow: "var(--shadow-card)" }}>
                  <span className="w-4 text-center text-sm font-semibold text-muted">{k + 1}</span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-sm font-semibold">{c.name}</span>
                    <span className="block truncate text-xs text-muted">{c.industry}</span>
                  </span>
                  <ScoreBadge score={c.overallScore} size="sm" />
                </Link>
              </li>
            ))}
          </ol>
        </div>
        </div>
      </section>

      <div className="grid gap-8 lg:grid-cols-[1fr_20rem]">
        <section>
          <div className="section-title">
            <h2>Өндөр оноотой компаниуд</h2>
            <Link href="/companies" className="text-sm">Бүгдийг харах</Link>
          </div>
          <ul className="box overflow-hidden">
            {top.map((c) => (
              <CompanyRow key={c.id} c={c} />
            ))}
          </ul>
        </section>

        <aside className="space-y-6">
          <section>
            <h2 className="mb-3">Сүүлийн үнэлгээнүүд</h2>
            <ul className="box divide-y divide-line overflow-hidden">
              {latest.map((r, k) => {
                const avg = r.average;
                return (
                  <li key={k} className="p-4 text-sm transition hover:bg-[#fafbfc]">
                    <Link href={`/companies/${r.companySlug}?tab=reviews`} className="font-semibold text-ink">{r.companyName}</Link>
                    <div className="mt-0.5 flex flex-wrap items-center gap-x-2 text-muted">
                      <Stars value={avg} /> {r.jobTitle} · {fmtDate(r.createdAt)}
                    </div>
                    <p className="mt-1.5 line-clamp-2 text-[#374151]">{r.pros}</p>
                  </li>
                );
              })}
            </ul>
          </section>
          <section className="rounded-2xl bg-ink p-5 text-sm text-white">
            <h3 className="mb-1">Оноо хэрхэн гардаг вэ?</h3>
            <p className="text-white/70">
              7 шалгуурын одыг олон улсын судалгаанд тулгуурлан AHP аргаар тогтоосон жингээр нэгтгэнэ. 5-аас цөөн үнэлгээтэй компанид оноо
              гаргахгүй. <Link href="/help" className="font-semibold text-white underline">Дэлгэрэнгүй</Link>
            </p>
          </section>
        </aside>
      </div>
      <CompareBar />
    </div>
  );
}
