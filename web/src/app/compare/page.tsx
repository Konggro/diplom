import Link from "next/link";
import { api } from "@/lib/api";
import { searchCompanies } from "@/lib/queries";
import type { Breakdown, Company } from "@/lib/types";
import { ScoreBadge } from "@/components/ui";
import { fmtMoney } from "@/lib/format";

export const metadata = { title: "Компаниудыг харьцуулах" };

export default async function ComparePage({ searchParams }: { searchParams: Promise<{ c?: string; add?: string; remove?: string }> }) {
  const sp = await searchParams;
  let slugs = (sp.c ?? "").split(",").filter(Boolean);
  if (sp.add && !slugs.includes(sp.add)) slugs.push(sp.add);
  if (sp.remove) slugs = slugs.filter((s) => s !== sp.remove);
  const tooMany = slugs.length > 4;
  slugs = slugs.slice(0, 4);

  const [items, all] = await Promise.all([
    slugs.length ? api<{ company: Company; breakdown: Breakdown; medianSalary: number | null }[]>(`/api/companies/compare?slugs=${encodeURIComponent(slugs.join(","))}`, { token: null }) : [],
    searchCompanies({ sort: "name" }, 200),
  ]);
  const data = items.map((x) => ({ c: x.company, b: x.breakdown, salary: x.medianSalary }));
  const ordered = data.map((d) => d.c);
  const criteria = data[0]?.b.criteria ?? [];
  const best = (i: number) => Math.max(...data.map((d) => d.b.criteria[i].average ?? -1));
  const cParam = ordered.map((c) => c.slug).join(",");

  return (
    <div className="space-y-5">
      <h1>Компаниудыг харьцуулах</h1>
      {tooMany && <p className="notice notice-warn">Хамгийн ихдээ 4 компани харьцуулна.</p>}
      {ordered.length < 4 && (
        <form action="/compare" className="flex max-w-lg gap-2">
          <input type="hidden" name="c" value={cParam} />
          <select name="add" className="select" required defaultValue="" aria-label="Компани нэмэх">
            <option value="" disabled>Компани нэмэх...</option>
            {all.filter((a) => !slugs.includes(a.slug)).map((a) => <option key={a.slug} value={a.slug}>{a.name}</option>)}
          </select>
          <button className="btn">Нэмэх</button>
        </form>
      )}
      {ordered.length < 2 ? (
        <p className="text-muted">Харьцуулахын тулд 2–4 компани сонгоно уу. Хайлтын жагсаалтаас &quot;Харьцуулах&quot; гэж тэмдэглэж болно.</p>
      ) : (
        <div className="box overflow-x-auto px-2">
          <table className="table">
            <thead>
              <tr>
                <th className="w-48"></th>
                {data.map(({ c }) => (
                  <th key={c.id} className="min-w-36 align-bottom">
                    <Link href={`/companies/${c.slug}`} className="text-[15px] text-ink">{c.name}</Link>
                    <div><Link href={`/compare?c=${cParam}&remove=${c.slug}`} className="text-xs font-normal">Хасах</Link></div>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              <tr>
                <td className="font-semibold">Нийт оноо</td>
                {data.map(({ c, b }) => <td key={c.id}><ScoreBadge score={b.stars} size="sm" /></td>)}
              </tr>
              <tr>
                <td className="font-semibold">Үнэлгээний тоо</td>
                {data.map(({ c, b }) => <td key={c.id}>{b.reviewCount}</td>)}
              </tr>
              {criteria.map((cr, i) => (
                <tr key={cr.code}>
                  <td>{cr.name}</td>
                  {data.map(({ c, b }) => {
                    const v = b.criteria[i].average;
                    return (
                      <td key={c.id} className={v != null && v === best(i) ? "font-bold text-accent" : ""}>
                        {v == null ? <span className="text-muted">Мэдээлэл хангалтгүй</span> : v.toFixed(1)}
                      </td>
                    );
                  })}
                </tr>
              ))}
              <tr>
                <td className="font-semibold">Цалингийн медиан</td>
                {data.map(({ c, salary }) => <td key={c.id}>{salary == null ? <span className="text-muted">Мэдээлэл хангалтгүй</span> : fmtMoney(salary)}</td>)}
              </tr>
              <tr>
                <td>Салбар</td>
                {data.map(({ c }) => <td key={c.id}>{c.industry}</td>)}
              </tr>
              <tr>
                <td>Байршил</td>
                {data.map(({ c }) => <td key={c.id}>{c.location}</td>)}
              </tr>
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
