import Link from "next/link";
import { fmtScore } from "@/lib/format";

/** Нийт оноо: ногоон дөрвөлжин доторх тоо. Оноо гараагүй бол саарал зураас. */
export function ScoreBadge({ score, size = "md" }: { score: number | null; size?: "sm" | "md" | "lg" }) {
  const cls = { sm: "h-8 min-w-10 text-sm", md: "h-10 min-w-12 text-lg", lg: "h-14 min-w-16 text-2xl" }[size];
  return (
    <span
      className={`inline-flex items-center justify-center rounded px-2 font-bold ${cls} ${
        score == null ? "bg-soft text-muted" : "bg-accent text-white"
      }`}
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
                <stop offset={`${fill * 100}%`} stopColor="#d9dcda" />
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
    <div className="grid grid-cols-[minmax(0,13rem)_1fr_2.5rem] items-center gap-3 py-1 text-sm">
      <span className="truncate">{label}</span>
      <span className="h-2 rounded bg-soft">
        <span className="block h-2 rounded bg-accent" style={{ width: `${Math.max(pct, value == null ? 0 : 3)}%` }} />
      </span>
      <span className="text-right font-semibold">{value == null ? "—" : value.toFixed(1)}</span>
    </div>
  );
}

export function Tabs({ items, active }: { items: { key: string; label: string; href: string }[]; active: string }) {
  return (
    <nav className="flex gap-1 overflow-x-auto overflow-y-hidden border-b border-line">
      {items.map((t) => (
        <Link
          key={t.key}
          href={t.href}
          scroll={false}
          className={`-mb-px whitespace-nowrap border-b-2 px-3 py-2 text-[15px] font-semibold no-underline hover:no-underline ${
            t.key === active ? "border-accent text-ink" : "border-transparent text-muted hover:text-ink"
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
  return <p className="py-6 text-center text-muted">{children}</p>;
}

export function CompanyLogo({ name, url, size = 48 }: { name: string; url?: string | null; size?: number }) {
  if (url)
    // eslint-disable-next-line @next/next/no-img-element
    return <img src={url} alt="" width={size} height={size} className="rounded border border-line object-contain" style={{ width: size, height: size }} />;
  return (
    <span
      className="inline-flex shrink-0 items-center justify-center rounded border border-line bg-soft font-bold text-muted"
      style={{ width: size, height: size, fontSize: size / 2.6 }}
      aria-hidden
    >
      {name.slice(0, 1)}
    </span>
  );
}
