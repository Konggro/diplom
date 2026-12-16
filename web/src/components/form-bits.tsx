import Link from "next/link";
import { fmtDate } from "@/lib/format";

export function FormHeader({ title, company, slug, children }: { title: string; company: string; slug: string; children?: React.ReactNode }) {
  return (
    <div className="mb-5">
      <Link href={`/companies/${slug}`} className="text-sm">← {company}</Link>
      <h1 className="mt-1">{title}</h1>
      {children}
    </div>
  );
}

export function YearNotice({ date }: { date: Date | string | null }) {
  if (!date) return null;
  return (
    <p className="notice notice-warn">
      Та энэ компанид {fmtDate(date)}-нд мэдээлэл оруулсан байна. Нэг компанид жилд нэг удаа оруулах тул шинээр илгээвэл өмнөх
      мэдээлэл архивлагдана. Засах бол <Link href="/me">Миний мэдээлэл</Link> хэсгээс засна уу.
    </p>
  );
}

export function Field({ label, htmlFor, hint, children }: { label: string; htmlFor?: string; hint?: string; children: React.ReactNode }) {
  return (
    <div>
      <label className="label" htmlFor={htmlFor}>{label}</label>
      {children}
      {hint && <p className="hint mt-1">{hint}</p>}
    </div>
  );
}
