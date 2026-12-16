import Link from "next/link";
import { api } from "@/lib/api";
import { requireUser } from "@/lib/session";
import { deleteEntry, toggleAnonymity, updateDisplayName } from "@/app/actions/account";
import { ActionForm } from "@/components/action-form";
import { SubmitButton } from "@/components/submit-button";
import { Stars } from "@/components/ui";
import { ConfirmButton } from "@/components/confirm-button";
import { DeleteAccount } from "./delete-account";
import { ROLE_LABEL, STATUS_LABEL } from "@/lib/constants";
import { fmtDate, fmtMoney } from "@/lib/format";
import type { Interview, Owned, Review, Salary, User } from "@/lib/types";

export const metadata = { title: "Миний бүртгэл" };

const MSG: Record<string, string> = {
  deleted: "Мэдээлэл устгагдлаа.",
  saved: "Хадгалагдлаа.",
  "need-name": "Нэрээ харуулахын тулд эхлээд доор харагдах нэрээ оруулна уу.",
};

export default async function MePage({ searchParams }: { searchParams: Promise<{ msg?: string; blocked?: string }> }) {
  const sp = await searchParams;
  const user = await requireUser("/me");
  const me = await api<{ user: User; reviews: Owned<Review>[]; salaries: Owned<Salary>[]; interviews: Owned<Interview>[] }>("/api/me");
  const { reviews, salaries, interviews } = me;

  return (
    <div className="space-y-8">
      <div>
        <h1>Миний бүртгэл</h1>
        <p className="text-muted">
          Утас: ****{user.phoneLast4 ?? "????"} · {ROLE_LABEL[user.role]}
          {user.companySlug && <> · <Link href={`/companies/${user.companySlug}`}>{user.companyName}</Link></>}
        </p>
      </div>
      {(sp.blocked || user.isBlocked) && <p className="notice notice-error">Таны эрх хязгаарлагдсан байна. Мэдээлэл оруулах боломжгүй.</p>}
      {sp.msg && MSG[sp.msg] && <p className="notice notice-ok">{MSG[sp.msg]}</p>}

      <section>
        <h2 className="mb-2">Миний оруулсан мэдээлэл</h2>
        <p className="hint mb-3">
          Таны мэдээлэл бүртгэлтэй шууд холбогдоогүй. Зөвхөн та нэвтэрсэн үедээ өөрийнхийгөө харж, засаж, устгана.
        </p>
        <div className="box overflow-x-auto px-2">
          <table className="table">
            <thead>
              <tr><th>Төрөл</th><th>Компани</th><th>Агуулга</th><th>Огноо</th><th>Төлөв</th><th></th></tr>
            </thead>
            <tbody>
              {reviews.map(({ company: c, entry: r }) => {
                const avg = r.ratings.reduce((a, x) => a + x.stars, 0) / (r.ratings.length || 1);
                return (
                  <tr key={r.id}>
                    <td>Үнэлгээ</td>
                    <td><Link href={`/companies/${c.slug}?tab=reviews`}>{c.name}</Link></td>
                    <td><Stars value={avg} size={12} /> {r.jobTitle} · {r.isAnonymous ? "Нэрээ нууцалсан" : `Нэртэй (${r.authorName})`}</td>
                    <td>{fmtDate(r.createdAt)}</td>
                    <td><Status s={r.status} /></td>
                    <td><Actions kind="review" id={r.id} slug={c.slug} editable={r.status === "PUBLISHED" || r.status === "DISPUTED"} anonymous={r.isAnonymous} /></td>
                  </tr>
                );
              })}
              {salaries.map(({ company: c, entry: s }) => {
                return (
                  <tr key={s.id}>
                    <td>Цалин</td>
                    <td><Link href={`/companies/${c.slug}?tab=salaries`}>{c.name}</Link></td>
                    <td>{s.jobCategory} · {fmtMoney(s.monthlySalary)}</td>
                    <td>{fmtDate(s.createdAt)}</td>
                    <td><Status s={s.status} /></td>
                    <td><Actions kind="salary" id={s.id} slug={c.slug} editable={s.status === "PUBLISHED" || s.status === "DISPUTED"} /></td>
                  </tr>
                );
              })}
              {interviews.map(({ company: c, entry: i }) => {
                return (
                  <tr key={i.id}>
                    <td>Ярилцлага</td>
                    <td><Link href={`/companies/${c.slug}?tab=interviews`}>{c.name}</Link></td>
                    <td>{i.position}</td>
                    <td>{fmtDate(i.createdAt)}</td>
                    <td><Status s={i.status} /></td>
                    <td><Actions kind="interview" id={i.id} slug={c.slug} editable={i.status === "PUBLISHED" || i.status === "DISPUTED"} anonymous={i.isAnonymous} /></td>
                  </tr>
                );
              })}
              {!reviews.length && !salaries.length && !interviews.length && (
                <tr><td colSpan={6} className="py-6 text-center text-muted">Та одоогоор мэдээлэл оруулаагүй байна. <Link href="/add">Мэдээлэл нэмэх</Link></td></tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="max-w-xl">
        <h2 className="mb-2">Харагдах нэр</h2>
        <ActionForm action={updateDisplayName} className="space-y-2">
          <p className="hint">Зөвхөн &quot;Нэрээ харуулах&quot;-ыг сонгосон үед таны мэдээлэл дээр харагдана.</p>
          <div className="flex gap-2">
            <input name="displayName" defaultValue={user.displayName ?? ""} maxLength={40} className="input" aria-label="Харагдах нэр" />
            <SubmitButton className="btn">Хадгалах</SubmitButton>
          </div>
        </ActionForm>
      </section>

      {user.role === "USER" && (
        <section className="max-w-xl">
          <h2 className="mb-1">Компанийн төлөөлөгч үү?</h2>
          <p className="text-[15px]">Компаниа баталгаажуулж, үнэлгээнд хариу бичих бол <Link href="/business/register">хүсэлт гаргана уу</Link>.</p>
        </section>
      )}

      <section className="max-w-xl border-t border-line pt-6">
        <h2 className="mb-1">Бүртгэл устгах</h2>
        <p className="mb-3 text-[15px] text-muted">
          Хүний хувийн мэдээлэл хамгаалах тухай хуулийн дагуу бүртгэлээ бүрмөсөн устгах боломжтой. Таны утасны дугаарын хэш устгагдана.
          Оруулсан үнэлгээ, цалингийн мэдээлэл нэрээ нууцалсан хэлбэрээр статистикт үлдэх бөгөөд та дахин засах боломжгүй болно.
        </p>
        <DeleteAccount />
      </section>
    </div>
  );
}

function Status({ s }: { s: keyof typeof STATUS_LABEL }) {
  const cls = s === "PUBLISHED" ? "text-accent" : s === "DISPUTED" ? "text-[#7a5b00]" : "text-muted";
  return <span className={`text-sm font-semibold ${cls}`}>{STATUS_LABEL[s]}</span>;
}

function Actions({ kind, id, slug, editable, anonymous }: { kind: "review" | "salary" | "interview"; id: string; slug: string; editable: boolean; anonymous?: boolean }) {
  return (
    <div className="flex flex-wrap gap-2 whitespace-nowrap text-sm">
      {editable && <Link href={`/companies/${slug}/${kind}?edit=${id}`}>Засах</Link>}
      {editable && anonymous !== undefined && (
        <form action={toggleAnonymity}>
          <input type="hidden" name="kind" value={kind} />
          <input type="hidden" name="id" value={id} />
          <button className="cursor-pointer text-accent hover:underline">{anonymous ? "Нэрээ харуулах" : "Нэрээ нууцлах"}</button>
        </form>
      )}
      <form action={deleteEntry}>
        <input type="hidden" name="kind" value={kind} />
        <input type="hidden" name="id" value={id} />
        <ConfirmButton message="Энэ мэдээллийг устгах уу? Буцаах боломжгүй.">Устгах</ConfirmButton>
      </form>
    </div>
  );
}

