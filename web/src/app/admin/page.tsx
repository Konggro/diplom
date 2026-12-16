import Link from "next/link";
import { api, apiOrNull } from "@/lib/api";
import type { Company, CompanyRequest, Criterion, Disputed, Interview, Review, Salary, User } from "@/lib/types";
import { requireRole } from "@/lib/session";
import {
  addBannedWord,
  addCompany,
  decideRequest,
  findUserByPhone,
  moderate,
  removeBannedWord,
  revokeRep,
  setBlocked,
  toggleCompanyActive,
} from "@/app/actions/admin";
import { ActionForm } from "@/components/action-form";
import { SubmitButton } from "@/components/submit-button";
import { ConfirmButton } from "@/components/confirm-button";
import { Empty, ScoreBadge, Tabs } from "@/components/ui";
import { CriteriaEditor } from "./criteria-editor";
import { COMPANY_SIZES, CONTRACT_TYPE_LABEL, EMPLOYMENT_LABEL, INDUSTRIES, LOCATIONS, ROLE_LABEL } from "@/lib/constants";
import { daysSince, fmtDate, fmtMoney } from "@/lib/format";

export const metadata = { title: "Админ" };

type SP = { tab?: string; msg?: string; uid?: string };
const TABS = ["requests", "moderation", "users", "criteria", "companies", "words"] as const;

export default async function AdminPage({ searchParams }: { searchParams: Promise<SP> }) {
  const sp = await searchParams;
  await requireRole(["ADMIN"], "/admin");
  const tab = (TABS as readonly string[]).includes(sp.tab ?? "") ? sp.tab! : "requests";
  const { pendingRequests, disputed } = await api<{ pendingRequests: number; disputed: number }>("/api/admin/counts");

  return (
    <div className="space-y-4">
      <h1>Админ</h1>
      {sp.msg && <p className="notice notice-ok">{sp.msg}</p>}
      <Tabs
        active={tab}
        items={[
          { key: "requests", label: `Компанийн хүсэлт (${pendingRequests})`, href: "/admin?tab=requests" },
          { key: "moderation", label: `Маргаантай (${disputed})`, href: "/admin?tab=moderation" },
          { key: "users", label: "Хэрэглэгч", href: "/admin?tab=users" },
          { key: "criteria", label: "Шалгуурын жин", href: "/admin?tab=criteria" },
          { key: "companies", label: "Компаниуд", href: "/admin?tab=companies" },
          { key: "words", label: "Хориотой үг", href: "/admin?tab=words" },
        ]}
      />
      {tab === "requests" && <Requests />}
      {tab === "moderation" && <Moderation />}
      {tab === "users" && <Users uid={sp.uid} />}
      {tab === "criteria" && <Criteria />}
      {tab === "companies" && <Companies />}
      {tab === "words" && <Words />}
    </div>
  );
}

async function Requests() {
  const { pending, decided } = await api<{ pending: CompanyRequest[]; decided: CompanyRequest[] }>("/api/admin/requests");
  const ageDays = daysSince;
  return (
    <div className="space-y-6">
      {pending.length ? (
        pending.map((r) => (
          <article key={r.id} className="box space-y-3 p-4">
            <div className="flex flex-wrap items-baseline gap-x-3">
              <h2 className="text-base">{r.companyName}</h2>
              <span className="tag">{r.existingCompanyName ? "Байгаа компанийг өөрийн болгох" : "Шинэ компани"}</span>
              <span className="text-sm text-muted">Илгээсэн {fmtDate(r.createdAt)}</span>
            </div>
            <dl className="grid gap-x-4 gap-y-1 text-sm sm:grid-cols-[12rem_1fr]">
              <dt className="text-muted">Регистрийн дугаар</dt><dd>{r.registerNumber}</dd>
              <dt className="text-muted">Салбар, байршил</dt><dd>{r.industry} · {r.location}</dd>
              {r.website && <><dt className="text-muted">Вэб</dt><dd>{r.website}</dd></>}
              <dt className="text-muted">Албан и-мэйл</dt><dd>{r.officialEmail} <span className="tag">Код баталгаажсан</span></dd>
              <dt className="text-muted">Лавлагааны огноо</dt>
              <dd>{fmtDate(r.registryIssuedAt)} ({ageDays(r.registryIssuedAt)} хоногийн өмнө){ageDays(r.registryIssuedAt) > 30 && <span className="ml-2 font-semibold text-danger">30 хоногоос хуучин</span>}</dd>
              <dt className="text-muted">Баримтууд</dt>
              <dd className="flex gap-4">
                {r.registryDocPath && <a href={`/admin/files?r=${r.id}&w=registry`} target="_blank" rel="noreferrer">Улсын бүртгэлийн лавлагаа</a>}
                {r.authDocPath && <a href={`/admin/files?r=${r.id}&w=auth`} target="_blank" rel="noreferrer">{r.authDocType === "ID_CARD" ? "Иргэний үнэмлэх" : "Итгэмжлэл"}</a>}
              </dd>
            </dl>
            <p className="hint">Лавлагаан дахь нэр, регистр, гүйцэтгэх захирал нь баримттай таарч байгааг шалгана уу.</p>
            <form action={decideRequest} className="flex flex-wrap items-end gap-2 border-t border-line pt-3">
              <input type="hidden" name="id" value={r.id} />
              <div className="min-w-64 flex-1">
                <label className="label" htmlFor={`reason-${r.id}`}>Татгалзах шалтгаан</label>
                <input id={`reason-${r.id}`} name="reason" className="input" placeholder="Жишээ: итгэмжлэлд тамга байхгүй" />
              </div>
              <SubmitButton className="btn btn-primary" name="decision" value="approve">Зөвшөөрөх</SubmitButton>
              <SubmitButton className="btn btn-danger" name="decision" value="reject">Татгалзах</SubmitButton>
            </form>
          </article>
        ))
      ) : (
        <div className="box"><Empty>Хүлээгдэж буй хүсэлт алга.</Empty></div>
      )}
      {decided.length > 0 && (
        <section>
          <h2 className="mb-2 text-base">Сүүлд шийдвэрлэсэн</h2>
          <table className="table box">
            <thead><tr><th>Компани</th><th>Шийдвэр</th><th>Огноо</th><th>Шалтгаан</th></tr></thead>
            <tbody>
              {decided.map((r) => (
                <tr key={r.id}>
                  <td>{r.companyName}</td>
                  <td className={r.status === "APPROVED" ? "text-accent" : "text-danger"}>{r.status === "APPROVED" ? "Зөвшөөрсөн" : "Татгалзсан"}</td>
                  <td>{r.decidedAt ? fmtDate(r.decidedAt) : ""}</td>
                  <td>{r.rejectReason}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="hint mt-1">Шийдвэр гарсан хүсэлтийн баримтын файл устгагдсан.</p>
        </section>
      )}
    </div>
  );
}

function ModForm({ kind, id }: { kind: string; id: string }) {
  return (
    <form action={moderate} className="mt-3 flex flex-wrap gap-2 border-t border-line pt-3">
      <input type="hidden" name="kind" value={kind} />
      <input type="hidden" name="id" value={id} />
      <SubmitButton className="btn btn-primary btn-sm" name="decision" value="publish">Нийтлэх</SubmitButton>
      <SubmitButton className="btn btn-sm" name="decision" value="invalidate">Хүчингүй болгох</SubmitButton>
      <SubmitButton className="btn btn-danger btn-sm" name="decision" value="block">Хүчингүй болгож, зохиогчийг хаах</SubmitButton>
    </form>
  );
}

async function Moderation() {
  const { reviews, salaries, interviews } = await api<{ reviews: Disputed<Review>[]; salaries: Disputed<Salary>[]; interviews: Disputed<Interview>[] }>("/api/admin/moderation");
  if (!reviews.length && !salaries.length && !interviews.length) return <div className="box"><Empty>Маргаантай мэдээлэл алга.</Empty></div>;
  return (
    <div className="space-y-4">
      <p className="hint">
        Хувийн мэдээлэл, доромжлол, нотолгоогүй бодит баримтын шинжтэй мэдэгдэл агуулсан бол хүчингүй болгоно. Хүчингүй үнэлгээ оноонд тооцогдохгүй.
      </p>
      {reviews.map(({ companyName, companySlug, entry: r }) => (
        <article key={r.id} className="box p-4 text-[15px]">
          <ModHead type="Үнэлгээ" company={{ name: companyName, slug: companySlug }} date={r.createdAt} reason={r.flagReason} />
          <p className="text-sm text-muted">{r.jobTitle} · {EMPLOYMENT_LABEL[r.employmentStatus]}</p>
          <p><b className="text-accent">Давуу:</b> {r.pros}</p>
          <p><b className="text-danger">Сул:</b> {r.cons}</p>
          <ModForm kind="review" id={r.id} />
        </article>
      ))}
      {interviews.map(({ companyName, companySlug, entry: i }) => (
        <article key={i.id} className="box p-4 text-[15px]">
          <ModHead type="Ярилцлага" company={{ name: companyName, slug: companySlug }} date={i.createdAt} reason={i.flagReason} />
          <p><b>{i.position}</b></p>
          <p>{i.stages}</p>
          <p>{i.questions}</p>
          <ModForm kind="interview" id={i.id} />
        </article>
      ))}
      {salaries.map(({ companyName, companySlug, entry: s }) => (
        <article key={s.id} className="box p-4 text-[15px]">
          <ModHead type="Цалин" company={{ name: companyName, slug: companySlug }} date={s.createdAt} reason={s.flagReason} />
          <p>{s.jobCategory} · {fmtMoney(s.monthlySalary)} · {CONTRACT_TYPE_LABEL[s.contractType]}</p>
          <p>{s.extraDuties}</p>
          <ModForm kind="salary" id={s.id} />
        </article>
      ))}
    </div>
  );
}

async function Users({ uid }: { uid?: string }) {
  const [found, { blocked, reps, admins, total }] = await Promise.all([
    uid ? apiOrNull<User>(`/api/admin/users/${encodeURIComponent(uid)}`).catch(() => null) : null,
    api<{ blocked: User[]; reps: User[]; admins: number; total: number }>("/api/admin/users"),
  ]);
  const head = <thead><tr><th>ID</th><th>Утас</th><th>Эрх</th><th>Бүртгүүлсэн</th><th>Төлөв</th><th></th></tr></thead>;
  return (
    <div className="space-y-6">
      <p className="text-sm text-muted">Нийт {total} хэрэглэгч, {admins} админ. Утасны дугаарыг хэшээр хадгалдаг тул зөвхөн бүтэн дугаараар хайна.</p>
      <form action={findUserByPhone} className="flex max-w-sm gap-2">
        <input name="phone" className="input" placeholder="Утасны дугаар" inputMode="numeric" required aria-label="Утасны дугаар" />
        <SubmitButton className="btn">Хайх</SubmitButton>
      </form>
      {found && <table className="table box">{head}<tbody><UserRow u={found} company={found.companyName ?? undefined} /></tbody></table>}
      <section>
        <h2 className="mb-2 text-base">Компанийн төлөөлөгчид</h2>
        {reps.length ? <table className="table box">{head}<tbody>{reps.map((u) => <UserRow key={u.id} u={u} company={u.companyName ?? undefined} />)}</tbody></table> : <p className="text-muted">Алга.</p>}
      </section>
      <section>
        <h2 className="mb-2 text-base">Эрх хаагдсан хэрэглэгчид</h2>
        {blocked.length ? <table className="table box">{head}<tbody>{blocked.map((u) => <UserRow key={u.id} u={u} />)}</tbody></table> : <p className="text-muted">Алга.</p>}
      </section>
    </div>
  );
}

async function Criteria() {
  const criteria = await api<Criterion[]>("/api/criteria");
  return (
    <div className="box p-4">
      <CriteriaEditor criteria={criteria.map((c) => ({ code: c.code, name: c.name, weight: c.weight, pairwise: c.pairwise }))} />
    </div>
  );
}

async function Companies() {
  const companies = await api<Company[]>("/api/admin/companies");
  return (
    <div className="grid gap-6 lg:grid-cols-[1fr_18rem]">
      <table className="table box">
        <thead><tr><th>Нэр</th><th>Салбар</th><th>Үнэлгээ</th><th>Оноо</th><th>Төлөв</th><th></th></tr></thead>
        <tbody>
          {companies.map((c) => (
            <tr key={c.id}>
              <td><Link href={`/companies/${c.slug}`}>{c.name}</Link>{c.isVerified && <span className="tag ml-1">Баталгаажсан</span>}</td>
              <td>{c.industry}</td>
              <td>{c.reviewCount}</td>
              <td><ScoreBadge score={c.overallScore} size="sm" /></td>
              <td>{c.isActive ? "Идэвхтэй" : <span className="text-muted">Нуусан</span>}</td>
              <td>
                <form action={toggleCompanyActive}>
                  <input type="hidden" name="id" value={c.id} />
                  <button className="cursor-pointer text-sm text-accent hover:underline">{c.isActive ? "Нуух" : "Идэвхжүүлэх"}</button>
                </form>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <ActionForm action={addCompany} className="box h-fit space-y-3 p-4">
        <h2 className="text-base">Компани нэмэх</h2>
        <input name="name" className="input" placeholder="Нэр" required aria-label="Нэр" />
        <select name="industry" className="select" required defaultValue="" aria-label="Салбар">
          <option value="" disabled>Салбар</option>
          {INDUSTRIES.map((i) => <option key={i}>{i}</option>)}
        </select>
        <select name="location" className="select" required defaultValue="Улаанбаатар" aria-label="Байршил">
          {LOCATIONS.map((i) => <option key={i}>{i}</option>)}
        </select>
        <select name="size" className="select" defaultValue="" aria-label="Ажилтны тоо">
          <option value="">Ажилтны тоо</option>
          {COMPANY_SIZES.map((i) => <option key={i}>{i}</option>)}
        </select>
        <input name="registerNumber" className="input" placeholder="Регистрийн дугаар (заавал биш)" inputMode="numeric" aria-label="Регистрийн дугаар" />
        <SubmitButton>Нэмэх</SubmitButton>
      </ActionForm>
    </div>
  );
}

async function Words() {
  const words = await api<{ id: string; word: string }[]>("/api/admin/words");
  return (
    <div className="max-w-xl space-y-4">
      <p className="hint">Эдгээр үг бичвэрт орсон бол мэдээлэл автоматаар &quot;Шалгагдаж буй&quot; төлөвтэй болж, энд ирнэ. Утас, и-мэйл, регистрийн дугаарыг тусад нь илрүүлдэг.</p>
      <form action={addBannedWord} className="flex gap-2">
        <input name="word" className="input" placeholder="Шинэ үг" required aria-label="Шинэ үг" />
        <SubmitButton className="btn">Нэмэх</SubmitButton>
      </form>
      <ul className="flex flex-wrap gap-2">
        {words.map((w) => (
          <li key={w.id} className="tag flex items-center gap-1 text-sm">
            {w.word}
            <form action={removeBannedWord}>
              <input type="hidden" name="id" value={w.id} />
              <button className="cursor-pointer text-danger" aria-label={`${w.word} устгах`}>✕</button>
            </form>
          </li>
        ))}
      </ul>
    </div>
  );
}

function UserRow({ u, company }: { u: User; company?: string }) {
  return (
    <tr>
      <td className="font-mono text-xs">{u.id.slice(0, 8)}</td>
      <td>****{u.phoneLast4}</td>
      <td>{ROLE_LABEL[u.role]}{company ? ` · ${company}` : ""}</td>
      <td>{fmtDate(u.createdAt)}</td>
      <td>{u.isBlocked ? <span className="font-semibold text-danger">Хаагдсан</span> : "Идэвхтэй"}</td>
      <td className="flex gap-3">
        <form action={setBlocked}>
          <input type="hidden" name="id" value={u.id} />
          <input type="hidden" name="blocked" value={u.isBlocked ? "0" : "1"} />
          <button className={`cursor-pointer text-sm ${u.isBlocked ? "text-accent" : "text-danger"} hover:underline`}>{u.isBlocked ? "Эрх сэргээх" : "Эрх хаах"}</button>
        </form>
        {u.role === "COMPANY_REP" && (
          <form action={revokeRep}>
            <input type="hidden" name="id" value={u.id} />
            <ConfirmButton message="Төлөөлөгчийн эрхийг цуцлах уу?" className="cursor-pointer text-sm text-danger hover:underline">Төлөөлөгч цуцлах</ConfirmButton>
          </form>
        )}
      </td>
    </tr>
  );
}

function ModHead({ type, company, date, reason }: { type: string; company: { name: string; slug: string }; date: string; reason: string | null }) {
  return (
    <div className="mb-2">
      <div className="flex flex-wrap items-baseline gap-x-3">
        <span className="tag">{type}</span>
        <Link href={`/companies/${company.slug}`} className="font-semibold">{company.name}</Link>
        <span className="text-sm text-muted">{fmtDate(date)}</span>
      </div>
      {reason && <p className="mt-1 text-sm text-danger">{reason}</p>}
    </div>
  );
}
