import Link from "next/link";
import { searchCompanies } from "@/lib/queries";
import { CompanyRow } from "@/components/company-row";
import { CompareBar } from "@/components/compare";
import { INDUSTRIES, LOCATIONS } from "@/lib/constants";

export const metadata = { title: "Компани хайх" };

type SP = { q?: string; industry?: string; location?: string; min?: string; sort?: string };

export default async function CompaniesPage({ searchParams }: { searchParams: Promise<SP> }) {
  const sp = await searchParams;
  const sort = sp.sort === "name" || sp.sort === "reviews" ? sp.sort : "score";
  const results = await searchCompanies({
    q: sp.q,
    industry: sp.industry || undefined,
    location: sp.location || undefined,
    minScore: sp.min ? Number(sp.min) : undefined,
    sort,
  });

  return (
    <div className="grid gap-6 md:grid-cols-[14rem_1fr]">
      <form className="space-y-4" action="/companies">
        <div>
          <label className="label" htmlFor="q">Нэр</label>
          <input id="q" name="q" defaultValue={sp.q} className="input" placeholder="Компанийн нэр" />
        </div>
        <div>
          <label className="label" htmlFor="industry">Салбар</label>
          <select id="industry" name="industry" defaultValue={sp.industry ?? ""} className="select">
            <option value="">Бүгд</option>
            {INDUSTRIES.map((i) => <option key={i}>{i}</option>)}
          </select>
        </div>
        <div>
          <label className="label" htmlFor="location">Байршил</label>
          <select id="location" name="location" defaultValue={sp.location ?? ""} className="select">
            <option value="">Бүгд</option>
            {LOCATIONS.map((i) => <option key={i}>{i}</option>)}
          </select>
        </div>
        <div>
          <label className="label" htmlFor="min">Хамгийн бага оноо</label>
          <select id="min" name="min" defaultValue={sp.min ?? ""} className="select">
            <option value="">Бүгд</option>
            <option value="4">4.0-оос дээш</option>
            <option value="3.5">3.5-аас дээш</option>
            <option value="3">3.0-аас дээш</option>
          </select>
        </div>
        <div>
          <label className="label" htmlFor="sort">Эрэмбэ</label>
          <select id="sort" name="sort" defaultValue={sort} className="select">
            <option value="score">Оноогоор</option>
            <option value="reviews">Үнэлгээний тоогоор</option>
            <option value="name">Нэрээр</option>
          </select>
        </div>
        <button className="btn btn-primary w-full">Шүүх</button>
        <Link href="/companies" className="block text-center text-sm">Шүүлтүүр арилгах</Link>
      </form>

      <section>
        <h1 className="mb-1">{sp.q ? `"${sp.q}" хайлтын үр дүн` : "Компаниуд"}</h1>
        <p className="mb-3 text-sm text-muted">{results.length} компани олдлоо</p>
        {results.length ? (
          <ul className="box overflow-hidden">
            {results.map((c) => <CompanyRow key={c.id} c={c} />)}
          </ul>
        ) : (
          <div className="box p-6 text-center">
            <p className="mb-2 font-semibold">Компани олдсонгүй</p>
            <p className="text-sm text-muted">
              Өөр нэрээр хайж үзнэ үү. Компанийн төлөөлөгч бол <Link href="/business/register">компаниа бүртгүүлэх хүсэлт</Link> гаргана уу.
            </p>
          </div>
        )}
      </section>
      <CompareBar />
    </div>
  );
}
