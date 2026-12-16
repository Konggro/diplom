import Link from "next/link";
import { searchCompanies } from "@/lib/queries";
import { getCurrentUser } from "@/lib/session";
import { CompanyLogo } from "@/components/ui";

export const metadata = { title: "Мэдээлэл нэмэх" };

export default async function AddPage({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const { q } = await searchParams;
  const [user, results] = await Promise.all([getCurrentUser(), q ? searchCompanies({ q, sort: "name" }, 20) : Promise.resolve([])]);
  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div>
        <h1>Мэдээлэл нэмэх</h1>
        <p className="hint">Ажиллаж байсан компаниа хайгаад үнэлгээ, цалин эсвэл ярилцлагын туршлагаа оруулна уу.</p>
      </div>
      {!user && (
        <p className="notice notice-warn">
          Мэдээлэл оруулахын тулд <Link href="/login?next=/add">утасны дугаараар нэвтэрнэ</Link>. Таны мэдээлэл бүртгэлтэй тань шууд холбогдохгүй.
        </p>
      )}
      <form className="flex" action="/add">
        <input name="q" defaultValue={q} className="input rounded-r-none" placeholder="Компанийн нэр" autoFocus aria-label="Компанийн нэр" />
        <button className="btn btn-primary rounded-l-none">Хайх</button>
      </form>
      {q && (
        <ul className="box px-4">
          {results.map((c) => (
            <li key={c.id} className="flex flex-wrap items-center gap-3 border-b border-line py-3 last:border-0">
              <CompanyLogo name={c.name} url={c.logoUrl} size={36} />
              <span className="min-w-0 flex-1 font-semibold">{c.name}</span>
              <Link className="btn btn-primary btn-sm" href={`/companies/${c.slug}/review`}>Үнэлгээ</Link>
              <Link className="btn btn-sm" href={`/companies/${c.slug}/salary`}>Цалин</Link>
              <Link className="btn btn-sm" href={`/companies/${c.slug}/interview`}>Ярилцлага</Link>
            </li>
          ))}
          {!results.length && (
            <li className="py-6 text-center text-muted">
              Компани олдсонгүй. Компани зөвхөн төлөөлөгч нь бүртгүүлсний дараа нэмэгдэнэ. <Link href="/business/register">Компани бүртгүүлэх</Link>
            </li>
          )}
        </ul>
      )}
    </div>
  );
}
