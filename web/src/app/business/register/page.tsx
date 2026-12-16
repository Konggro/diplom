import Link from "next/link";
import { api, apiOrNull } from "@/lib/api";
import type { Company, MyRequest } from "@/lib/types";
import { requireUser } from "@/lib/session";
import { INDUSTRIES, LOCATIONS, REQUEST_STATUS_LABEL } from "@/lib/constants";
import { fmtDate } from "@/lib/format";
import { RegisterForm } from "./register-form";

export const metadata = { title: "Компани бүртгүүлэх" };

export default async function RegisterPage({ searchParams }: { searchParams: Promise<{ q?: string; claim?: string; new?: string }> }) {
  const sp = await searchParams;
  const user = await requireUser("/business/register");
  const requests = await api<MyRequest[]>("/api/business/requests");
  const pending = requests.find((r) => r.status === "PENDING");

  const claim = sp.claim ? await apiOrNull<Company>(`/api/business/lookup/${encodeURIComponent(sp.claim)}`).catch(() => null) : null;
  const results = sp.q ? await api<Company[]>(`/api/business/lookup?q=${encodeURIComponent(sp.q)}`) : [];
  const showForm = user.role === "USER" && !pending && (claim || sp.new);

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1>Компани бүртгүүлэх</h1>
        <p className="text-muted">
          Компанийн төлөөлөгч болсноор компанийн мэдээллээ засаж, үнэлгээнд олон нийтэд нээлттэй хариу бичнэ. Хүсэлтийг админ баримтаар шалгаж зөвшөөрнө.
        </p>
      </div>

      {requests.length > 0 && (
        <section>
          <h2 className="mb-2">Миний хүсэлтүүд</h2>
          <table className="table box">
            <thead><tr><th>Компани</th><th>Илгээсэн</th><th>Төлөв</th><th>Тайлбар</th></tr></thead>
            <tbody>
              {requests.map((r) => (
                <tr key={r.id}>
                  <td>{r.companyName}</td>
                  <td>{fmtDate(r.createdAt)}</td>
                  <td className={r.status === "APPROVED" ? "font-semibold text-accent" : r.status === "REJECTED" ? "font-semibold text-danger" : "font-semibold"}>{REQUEST_STATUS_LABEL[r.status]}</td>
                  <td>{r.rejectReason ?? (r.status === "APPROVED" ? <Link href="/business">Компанийн самбар</Link> : "Админ шалгаж байна")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}

      {user.role !== "USER" ? (
        <p className="notice notice-ok">Та {user.role === "ADMIN" ? "админ" : "компанийн төлөөлөгч"} эрхтэй байна.{user.role === "COMPANY_REP" && <> <Link href="/business">Компанийн самбар</Link></>}</p>
      ) : pending ? null : showForm ? (
        <>
          {claim?.isVerified ? (
            <p className="notice notice-error">Энэ компани аль хэдийн баталгаажсан төлөөлөгчтэй байна.</p>
          ) : (
            <RegisterForm
              claim={claim ? { id: claim.id, name: claim.name, industry: claim.industry, location: claim.location } : null}
              industries={INDUSTRIES}
              locations={LOCATIONS}
              defaultName={sp.q ?? ""}
            />
          )}
          <Link href="/business/register" className="text-sm">← Өөр компани хайх</Link>
        </>
      ) : (
        <section className="space-y-3">
          <h2>Компаниа хайх</h2>
          <form className="flex max-w-lg">
            <input name="q" defaultValue={sp.q} className="input rounded-r-none" placeholder="Нэр эсвэл регистрийн дугаар" required aria-label="Компани хайх" />
            <button className="btn btn-primary rounded-l-none">Хайх</button>
          </form>
          {sp.q && (
            <ul className="box px-4">
              {results.map((c) => (
                <li key={c.id} className="flex items-center gap-3 border-b border-line py-3 last:border-0">
                  <span className="flex-1"><b>{c.name}</b> <span className="text-sm text-muted">· {c.industry} · {c.location}</span></span>
                  {c.isVerified ? <span className="tag">Төлөөлөгчтэй</span> : <Link className="btn btn-sm" href={`/business/register?claim=${c.id}`}>Энэ компанийг өөрийн болгох</Link>}
                </li>
              ))}
              <li className="py-3 text-[15px]">
                {results.length ? "Жагсаалтад байхгүй юу? " : "Компани олдсонгүй. "}
                <Link href={`/business/register?new=1&q=${encodeURIComponent(sp.q)}`}>Шинэ компани бүртгүүлэх</Link>
              </li>
            </ul>
          )}
        </section>
      )}
    </div>
  );
}
