import Link from "next/link";
import { api } from "@/lib/api";
import type { Company } from "@/lib/types";
import { CompanyRow } from "@/components/company-row";
import { CompareBar } from "@/components/compare";
import { Stars } from "@/components/ui";
import { fmtDate } from "@/lib/format";
import { INDUSTRIES } from "@/lib/constants";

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
    <div className="space-y-8">
      {error === "forbidden" && <p className="notice notice-error">Энэ хуудсыг үзэх эрхгүй байна.</p>}
      <section>
        <h1 className="mb-1">Ажил олгогчийн тухай үнэн мэдээлэл</h1>
        <p className="mb-4 text-muted">
          {totals[0]} компани · {totals[1]} үнэлгээ · {totals[2]} цалингийн мэдээлэл. Ажилтнууд нэрээ нууцлан бичдэг.
        </p>
        <form action="/companies" className="flex max-w-2xl">
          <input name="q" type="search" placeholder="Компанийн нэр" aria-label="Компанийн нэр" className="input rounded-r-none py-2.5 text-base" />
          <button className="btn btn-primary rounded-l-none px-6">Хайх</button>
        </form>
        <div className="mt-3 flex flex-wrap gap-2 text-sm">
          {INDUSTRIES.slice(0, 8).map((i) => (
            <Link key={i} href={`/companies?industry=${encodeURIComponent(i)}`} className="tag no-underline hover:bg-line">
              {i}
            </Link>
          ))}
        </div>
      </section>

      <div className="grid gap-8 lg:grid-cols-[1fr_20rem]">
        <section>
          <div className="mb-2 flex items-baseline justify-between">
            <h2>Өндөр оноотой компаниуд</h2>
            <Link href="/companies" className="text-sm">Бүгдийг харах</Link>
          </div>
          <ul className="box px-4">
            {top.map((c) => (
              <CompanyRow key={c.id} c={c} />
            ))}
          </ul>
        </section>

        <aside className="space-y-6">
          <section>
            <h2 className="mb-2">Сүүлийн үнэлгээнүүд</h2>
            <ul className="box divide-y divide-line">
              {latest.map((r, k) => {
                const avg = r.average;
                return (
                  <li key={k} className="p-3 text-sm">
                    <Link href={`/companies/${r.companySlug}?tab=reviews`} className="font-semibold">{r.companyName}</Link>
                    <div className="flex items-center gap-2 text-muted">
                      <Stars value={avg} /> {r.jobTitle} · {fmtDate(r.createdAt)}
                    </div>
                    <p className="mt-1 line-clamp-2">{r.pros}</p>
                  </li>
                );
              })}
            </ul>
          </section>
          <section className="box p-4 text-sm">
            <h3 className="mb-1">Оноо хэрхэн гардаг вэ?</h3>
            <p className="text-muted">
              7 шалгуурын одыг олон улсын судалгаанд тулгуурлан AHP аргаар тогтоосон жингээр нэгтгэнэ. 5-аас цөөн үнэлгээтэй компанид оноо
              гаргахгүй. <Link href="/help">Дэлгэрэнгүй</Link>
            </p>
          </section>
        </aside>
      </div>
      <CompareBar />
    </div>
  );
}
