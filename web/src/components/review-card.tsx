import { Stars, scoreTone } from "./ui";
import { EMPLOYMENT_LABEL } from "@/lib/constants";
import { fmtDate } from "@/lib/format";
import type { Review } from "@/lib/types";

export type ReviewForCard = Pick<Review, "id" | "jobTitle" | "employmentStatus" | "pros" | "cons" | "isAnonymous" | "authorName" | "createdAt" | "ratings" | "response">;

export function ReviewCard({ r, companyName, children }: { r: ReviewForCard; companyName: string; children?: React.ReactNode }) {
  const ratings = [...r.ratings].sort((a, b) => a.criterion.sortOrder - b.criterion.sortOrder);
  const avg = ratings.reduce((a, x) => a + x.stars, 0) / (ratings.length || 1);
  return (
    <article className="border-b border-line py-5 last:border-0" id={`r-${r.id}`}>
      <div className="flex items-start gap-3">
        <span className={`inline-flex h-10 min-w-10 items-center justify-center rounded-xl px-1.5 text-[15px] font-bold tabular-nums ${scoreTone(avg).soft}`}>
          {avg.toFixed(1)}
        </span>
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <span className="font-semibold">{r.jobTitle}</span>
            <Stars value={avg} size={15} />
          </div>
          <div className="text-sm text-muted">
            {EMPLOYMENT_LABEL[r.employmentStatus]} · {r.isAnonymous || !r.authorName ? "Нэрээ нууцалсан" : r.authorName} · {fmtDate(r.createdAt)}
          </div>
        </div>
      </div>
      <div className="mt-3 grid gap-3 text-[15px] sm:grid-cols-2">
        <div className="rounded-xl bg-accent-soft/60 px-4 py-3">
          <div className="mb-0.5 flex items-center gap-1.5 text-sm font-semibold text-accent-dark">
            <span className="h-1.5 w-1.5 rounded-full bg-accent" /> Давуу тал
          </div>
          <p className="whitespace-pre-line">{r.pros}</p>
        </div>
        <div className="rounded-xl bg-danger-soft/70 px-4 py-3">
          <div className="mb-0.5 flex items-center gap-1.5 text-sm font-semibold text-danger">
            <span className="h-1.5 w-1.5 rounded-full bg-danger" /> Сул тал
          </div>
          <p className="whitespace-pre-line">{r.cons}</p>
        </div>
      </div>
      <details className="mt-3 text-sm">
        <summary className="cursor-pointer font-medium text-muted hover:text-ink">Шалгуур тус бүрийн од</summary>
        <ul className="mt-2 grid gap-x-6 sm:grid-cols-2">
          {ratings.map((x) => (
            <li key={x.criterion.code} className="flex justify-between gap-2 border-b border-line py-1.5">
              <span>{x.criterion.name}</span>
              <Stars value={x.stars} size={12} />
            </li>
          ))}
        </ul>
      </details>
      {r.response && (
        <div className="mt-3 rounded-xl border border-line bg-[#fafbfc] px-4 py-3 text-sm">
          <div className="font-semibold">{companyName}-ийн хариу · <span className="font-normal text-muted">{fmtDate(r.response.createdAt)}</span></div>
          <p className="mt-0.5 whitespace-pre-line">{r.response.body}</p>
        </div>
      )}
      {children}
    </article>
  );
}
