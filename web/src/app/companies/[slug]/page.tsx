import Link from "next/link";
import { notFound } from "next/navigation";
import { api, apiOrNull } from "@/lib/api";
import { getCurrentUser } from "@/lib/session";
import { CompanyLogo, CriterionBar, Empty, NotEnough, ScoreBadge, Stars, Tabs } from "@/components/ui";
import { ReviewCard } from "@/components/review-card";
import { CompareBar, CompareToggle } from "@/components/compare";
import { CONTRACT_TYPE_LABEL, DIFFICULTY_LABEL, INTERVIEW_RESULT_LABEL } from "@/lib/constants";
import { fmtDate, fmtMoney } from "@/lib/format";
import type { CompanyDetail, ContractSummary, ContractType, Interview, Page, Review, SalaryStat } from "@/lib/types";

type Params = { slug: string };
type SP = { tab?: string; page?: string; msg?: string };
const PAGE = 10;
const detailOf = (slug: string) => apiOrNull<CompanyDetail>(`/api/companies/${encodeURIComponent(decodeURIComponent(slug))}`);

export async function generateMetadata({ params }: { params: Promise<Params> }) {
  const d = await detailOf((await params).slug);
  return { title: d ? `${d.company.name}: үнэлгээ, цалин` : "Компани олдсонгүй" };
}

export default async function CompanyPage({ params, searchParams }: { params: Promise<Params>; searchParams: Promise<SP> }) {
  const [{ slug }, sp] = await Promise.all([params, searchParams]);
  const detail = await detailOf(slug);
  if (!detail) notFound();
  const { company, breakdown } = detail;
  const user = await getCurrentUser();
  const isRep = user?.role === "COMPANY_REP" && user.companyId === company.id;
  const tab = ["reviews", "salaries", "interviews"].includes(sp.tab ?? "") ? sp.tab! : "overview";
  const base = `/companies/${company.slug}`;
  const counts = [detail.salaryCount, detail.interviewCount];

  return (
    <div className="space-y-5">
      {sp.msg && <p className="notice notice-ok">{sp.msg}</p>}
      {!company.isActive && (
        <p className="notice notice-warn">Компани баталгаажаагүй байна. Админ хүсэлтийг зөвшөөрсний дараа мэдээлэл оруулах боломжтой болно.</p>
      )}

      <section className="box flex flex-wrap items-start gap-5 p-6">
        <CompanyLogo name={company.name} url={company.logoUrl} size={72} />
        <div className="min-w-0 flex-1">
          <h1>
            {company.name}
            {company.isVerified && <span className="tag tag-ok ml-2 align-middle">✓ Баталгаажсан</span>}
          </h1>
          <p className="mt-1 text-muted">
            {company.industry} · {company.location}
            {company.size ? ` · ${company.size} ажилтан` : ""}
            {company.website && (
              <>
                {" · "}
                <a href={company.website} target="_blank" rel="noopener noreferrer nofollow">{company.website.replace(/^https?:\/\//, "")}</a>
              </>
            )}
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-3">
            <CompareToggle slug={company.slug} name={company.name} />
            {isRep && <Link href="/business" className="text-sm">Компанийн самбар</Link>}
          </div>
        </div>
        <div className="flex w-full items-center gap-3 rounded-2xl bg-[#fafbfc] p-3 sm:w-auto">
          <ScoreBadge score={company.overallScore} size="lg" />
          <div className="text-sm">
            {company.overallScore != null ? <Stars value={company.overallScore} size={16} /> : <span className="text-muted">Оноо гараагүй</span>}
            <div className="text-muted">{breakdown.reviewCount} үнэлгээ</div>
          </div>
        </div>
        {company.isActive && (
            <div className="flex w-full flex-wrap gap-2 border-t border-line pt-5">
            <Link href={`${base}/review`} className="btn btn-primary">Үнэлгээ бичих</Link>
            <Link href={`${base}/salary`} className="btn">Цалин оруулах</Link>
            <Link href={`${base}/interview`} className="btn">Ярилцлагын туршлага оруулах</Link>
          </div>
        )}
      </section>


      <Tabs
        active={tab}
        items={[
          { key: "overview", label: "Тойм", href: base },
          { key: "reviews", label: `Үнэлгээ (${breakdown.reviewCount})`, href: `${base}?tab=reviews` },
          { key: "salaries", label: `Цалин (${counts[0]})`, href: `${base}?tab=salaries` },
          { key: "interviews", label: `Ярилцлага (${counts[1]})`, href: `${base}?tab=interviews` },
        ]}
      />

      {tab === "overview" && <Overview detail={detail} base={base} />}
      {tab === "reviews" && <Reviews slug={company.slug} name={company.name} page={Math.max(1, Number(sp.page) || 1)} base={base} />}
      {tab === "salaries" && <Salaries slug={company.slug} />}
      {tab === "interviews" && <Interviews slug={company.slug} />}
      <CompareBar />
    </div>
  );
}

function Overview({ detail, base }: { detail: CompanyDetail; base: string }) {
  const { breakdown, contract, latestReviews: latest } = detail;
  const { name, description } = detail.company;
  return (
    <div className="grid gap-6 lg:grid-cols-[1fr_18rem]">
      <div className="space-y-6">
        <section>
          <h2 className="mb-3">Шалгуур тус бүрийн оноо</h2>
          {breakdown.visible ? (
            <div className="box p-5">
              {breakdown.criteria.map((c) => <CriterionBar key={c.code} label={c.name} value={c.average} />)}
              <p className="hint mt-2">Дундажийг сайтын нийт дундаж руу бага зэрэг тэгшитгэсэн бөгөөд нийт оноо нь шалгуурын жинг харгалзан тооцогдоно. <Link href="/help">Хэрхэн тооцдог вэ?</Link></p>
            </div>
          ) : (
            <NotEnough />
          )}
        </section>
        <section>
          <div className="section-title">
            <h2>Сүүлийн үнэлгээнүүд</h2>
            <Link href={`${base}?tab=reviews`} className="text-sm">Бүх үнэлгээ</Link>
          </div>
          <div className="box px-5">
            {latest.length ? latest.map((r) => <ReviewCard key={r.id} r={r} companyName={name} />) : <Empty>Одоогоор үнэлгээ алга. Эхний үнэлгээг та бичээрэй.</Empty>}
          </div>
        </section>
      </div>
      <aside className="space-y-4">
        {description && (
          <section className="box p-5 text-sm">
            <h3 className="mb-1">Компанийн тухай</h3>
            <p className="whitespace-pre-line text-muted">{description}</p>
          </section>
        )}
        <section className="box p-5 text-sm">
          <h3 className="mb-2">Гэрээний нөхцөл</h3>
          {contract ? (
            <ul className="space-y-1">
              <li><b>{contract.penalty}%</b> нь гэрээнд торгуулийн заалттай байсан</li>
              <li><b>{contract.probation}%</b> нь туршилтын хугацаатай ажилд орсон{contract.probationAvg ? ` (дунджаар ${contract.probationAvg} сар)` : ""}</li>
              <li><b>{contract.extra}%</b> нь ажлын байрны тодорхойлолтоос гадуур үүрэг гүйцэтгэдэг</li>
              <li><b>{contract.permanent}%</b> нь хугацаагүй гэрээтэй</li>
              <li className="text-muted">{contract.n} мэдээлэлд үндэслэв</li>
            </ul>
          ) : (
            <p className="text-muted">Мэдээлэл хангалтгүй (5-аас цөөн).</p>
          )}
        </section>
      </aside>
    </div>
  );
}

async function Reviews({ slug, name, page, base }: { slug: string; name: string; page: number; base: string }) {
  const { total, items: reviews } = await api<Page<Review>>(`/api/companies/${encodeURIComponent(slug)}/reviews?page=${page}&size=${PAGE}`, { token: null });
  const pages = Math.max(1, Math.ceil(total / PAGE));
  return (
    <section>
      <div className="box px-5">
        {reviews.length ? reviews.map((r) => <ReviewCard key={r.id} r={r} companyName={name} />) : <Empty>Одоогоор үнэлгээ алга.</Empty>}
      </div>
      {pages > 1 && (
        <nav className="mt-3 flex items-center justify-center gap-3 text-sm">
          {page > 1 ? <Link href={`${base}?tab=reviews&page=${page - 1}`}>← Өмнөх</Link> : <span className="text-muted">← Өмнөх</span>}
          <span>{page} / {pages}</span>
          {page < pages ? <Link href={`${base}?tab=reviews&page=${page + 1}`}>Дараах →</Link> : <span className="text-muted">Дараах →</span>}
        </nav>
      )}
    </section>
  );
}

async function Salaries({ slug }: { slug: string }) {
  const { stats, contractTypes } = await api<{ stats: SalaryStat[]; contractTypes: { contractType: ContractType; count: number }[]; contract: ContractSummary | null }>(
    `/api/companies/${encodeURIComponent(slug)}/salaries`,
    { token: null },
  );
  return (
    <section className="space-y-2">
      <p className="hint">Сарын цалин (татвар суутгахаас өмнө). Цалингийн мэдээлэл үргэлж нэрээ нууцалсан. Ангилалд 5-аас цөөн мэдээлэл байвал тоог харуулахгүй.</p>
      {stats.length ? (
        <div className="box overflow-x-auto">
          <table className="table">
            <thead>
              <tr><th>Албан тушаалын ангилал</th><th className="text-right">Хамгийн бага</th><th className="text-right">Медиан</th><th className="text-right">Хамгийн их</th><th className="text-right">Тоо</th></tr>
            </thead>
            <tbody>
              {stats.map((s) => (
                <tr key={s.category}>
                  <td className="font-semibold">{s.category}</td>
                  {s.visible ? (
                    <>
                      <td className="text-right">{fmtMoney(s.min)}</td>
                      <td className="text-right font-semibold">{fmtMoney(s.median)}</td>
                      <td className="text-right">{fmtMoney(s.max)}</td>
                    </>
                  ) : (
                    <td colSpan={3} className="text-right text-muted">Мэдээлэл хангалтгүй</td>
                  )}
                  <td className="text-right">{s.count}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="box"><Empty>Цалингийн мэдээлэл алга.</Empty></div>
      )}
      <ContractTypes rows={contractTypes} />
    </section>
  );
}

function ContractTypes({ rows }: { rows: { contractType: ContractType; count: number }[] }) {
  const n = rows.reduce((a, r) => a + r.count, 0);
  if (!n) return null;
  return (
    <p className="text-sm text-muted">
      Гэрээний төрөл: {rows.map((r) => `${CONTRACT_TYPE_LABEL[r.contractType]} ${Math.round((r.count / n) * 100)}%`).join(" · ")}
    </p>
  );
}

async function Interviews({ slug }: { slug: string }) {
  const items = await api<Interview[]>(`/api/companies/${encodeURIComponent(slug)}/interviews`, { token: null });
  return (
    <section className="box px-5">
      {items.length ? (
        items.map((i) => (
          <article key={i.id} className="border-b border-line py-4 last:border-0">
            <div className="flex flex-wrap items-center gap-x-3">
              <span className="font-semibold">{i.position}</span>
              <span className="tag">{INTERVIEW_RESULT_LABEL[i.result]}</span>
              <span className="text-sm text-muted">Хүндийн зэрэг: {DIFFICULTY_LABEL[i.difficulty]} ({i.difficulty}/5) · {i.isAnonymous || !i.authorName ? "Нэрээ нууцалсан" : i.authorName} · {fmtDate(i.createdAt)}</span>
            </div>
            <dl className="mt-2 grid gap-1 text-[15px] sm:grid-cols-[8rem_1fr]">
              <dt className="text-sm font-semibold text-muted">Шатууд</dt>
              <dd className="whitespace-pre-line">{i.stages}</dd>
              <dt className="text-sm font-semibold text-muted">Асуултууд</dt>
              <dd className="whitespace-pre-line">{i.questions}</dd>
            </dl>
          </article>
        ))
      ) : (
        <Empty>Ярилцлагын туршлага алга.</Empty>
      )}
    </section>
  );
}
