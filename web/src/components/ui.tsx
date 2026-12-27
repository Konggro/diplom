import Link from "next/link";
import { fmtScore } from "@/lib/format";

/** Онооны түвшний өнгө: 3.5+ ногоон, 2.5–3.5 шар, түүнээс доош улаан. */
export function scoreTone(score: number | null) {
  if (score == null) return { solid: "bg-soft text-muted", soft: "bg-soft text-muted", bar: "bg-[#d1d5db]" };
  if (score >= 3.5) return { solid: "bg-accent text-white", soft: "bg-accent-soft text-accent-dark", bar: "bg-accent" };
  if (score >= 2.5) return { solid: "bg-mid text-white", soft: "bg-mid-soft text-[#9a4d05]", bar: "bg-mid" };
  return { solid: "bg-danger text-white", soft: "bg-danger-soft text-danger", bar: "bg-danger" };
}

/** Нийт оноо: өнгөт дөрвөлжин доторх тоо. Оноо гараагүй бол саарал зураас. */
export function ScoreBadge({ score, size = "md" }: { score: number | null; size?: "sm" | "md" | "lg" }) {
  const cls = { sm: "h-8 min-w-10 rounded-lg text-sm", md: "h-11 min-w-13 rounded-xl text-lg", lg: "h-16 min-w-18 rounded-2xl text-[28px]" }[size];
  return (
    <span
      className={`inline-flex items-center justify-center px-2 font-bold tabular-nums tracking-tight ${cls} ${scoreTone(score).solid}`}
      title={score == null ? "Мэдээлэл хангалтгүй (5-аас цөөн үнэлгээ)" : "Нийт оноо, 5-аас"}
    >
      {fmtScore(score)}
    </span>
  );
}

export function Stars({ value, size = 14 }: { value: number; size?: number }) {
  return (
    <span className="inline-flex" aria-label={`${value} од`} title={`${value.toFixed(1)} / 5`}>
      {[1, 2, 3, 4, 5].map((i) => {
        const fill = Math.max(0, Math.min(1, value - i + 1));
        return (
          <svg key={i} width={size} height={size} viewBox="0 0 20 20" aria-hidden>
            <defs>
              <linearGradient id={`s${i}-${Math.round(fill * 100)}`}>
                <stop offset={`${fill * 100}%`} stopColor="var(--color-star)" />
                <stop offset={`${fill * 100}%`} stopColor="#e5e7eb" />
              </linearGradient>
            </defs>
            <path
              d="M10 1.5l2.6 5.5 6 .7-4.5 4.1 1.2 5.9L10 14.8 4.7 17.7l1.2-5.9L1.4 7.7l6-.7z"
              fill={`url(#s${i}-${Math.round(fill * 100)})`}
            />
          </svg>
        );
      })}
    </span>
  );
}

/** Шалгуурын дундаж 1–5-ыг хэвтээ зурвасаар. */
export function CriterionBar({ label, value }: { label: string; value: number | null }) {
  const pct = value == null ? 0 : ((value - 1) / 4) * 100;
  return (
    <div className="grid grid-cols-[minmax(0,1.3fr)_1fr_2rem] items-center gap-3 sm:grid-cols-[minmax(0,14rem)_1fr_2.5rem] sm:gap-4 py-2 text-sm">
      <span className="truncate font-medium text-[#374151]">{label}</span>
      <span className="h-2.5 overflow-hidden rounded-full bg-soft">
        <span className={`block h-full rounded-full ${scoreTone(value).bar}`} style={{ width: `${Math.max(pct, value == null ? 0 : 3)}%` }} />
      </span>
      <span className="text-right font-semibold tabular-nums">{value == null ? "—" : value.toFixed(1)}</span>
    </div>
  );
}

export function Tabs({ items, active }: { items: { key: string; label: string; href: string }[]; active: string }) {
  return (
    <nav className="flex gap-1 overflow-x-auto rounded-xl border border-line bg-white p-1" style={{ boxShadow: "var(--shadow-card)" }}>
      {items.map((t) => (
        <Link
          key={t.key}
          href={t.href}
          scroll={false}
          className={`rounded-lg px-4 py-2 text-[15px] font-semibold whitespace-nowrap no-underline transition hover:no-underline ${
            t.key === active ? "bg-ink text-white" : "text-muted hover:bg-soft hover:text-ink"
          }`}
        >
          {t.label}
        </Link>
      ))}
    </nav>
  );
}

export function NotEnough({ what = "үнэлгээ" }: { what?: string }) {
  return (
    <p className="notice notice-warn">
      Мэдээлэл хангалтгүй: {what} 5-аас цөөн байгаа тул нэрээ нууцлалтыг хамгаалахын тулд тоог харуулахгүй.
    </p>
  );
}

export function Empty({ children }: { children: React.ReactNode }) {
  return <p className="py-10 text-center text-muted">{children}</p>;
}

const LOGO_TONES = ["bg-[#e8f5ef] text-[#075c40]", "bg-[#eef2ff] text-[#3730a3]", "bg-[#fef3e2] text-[#9a4d05]", "bg-[#fdf2f8] text-[#9d174d]", "bg-[#ecfeff] text-[#155e75]", "bg-[#f5f3ff] text-[#5b21b6]"];

export function CompanyLogo({ name, url, size = 48 }: { name: string; url?: string | null; size?: number }) {
  if (url)
    // eslint-disable-next-line @next/next/no-img-element
    return <img src={url} alt="" width={size} height={size} className="rounded-xl border border-line bg-white object-contain" style={{ width: size, height: size }} />;
  const tone = LOGO_TONES[[...name].reduce((a, ch) => a + ch.charCodeAt(0), 0) % LOGO_TONES.length];
  return (
    <span
      className={`inline-flex shrink-0 items-center justify-center rounded-xl font-bold ${tone}`}
      style={{ width: size, height: size, fontSize: size / 2.5 }}
      aria-hidden
    >
      {name.slice(0, 1)}
    </span>
  );
}
