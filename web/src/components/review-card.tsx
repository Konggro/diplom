import { Stars } from "./ui";
import { EMPLOYMENT_LABEL } from "@/lib/constants";
import { fmtDate } from "@/lib/format";
import type { Review } from "@/lib/types";

export type ReviewForCard = Pick<Review, "id" | "jobTitle" | "employmentStatus" | "pros" | "cons" | "isAnonymous" | "authorName" | "createdAt" | "ratings" | "response">;

export function ReviewCard({ r, companyName, children }: { r: ReviewForCard; companyName: string; children?: React.ReactNode }) {
  const ratings = [...r.ratings].sort((a, b) => a.criterion.sortOrder - b.criterion.sortOrder);
  const avg = ratings.reduce((a, x) => a + x.stars, 0) / (ratings.length || 1);
  return (
    <article className="border-b border-line py-4 last:border-0" id={`r-${r.id}`}>
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <span className="text-lg font-bold">{avg.toFixed(1)}</span>
        <Stars value={avg} size={16} />
        <span className="font-semibold">{r.jobTitle}</span>
        <span className="text-sm text-muted">
          {EMPLOYMENT_LABEL[r.employmentStatus]} · {r.isAnonymous || !r.authorName ? "Нэрээ нууцалсан" : r.authorName} · {fmtDate(r.createdAt)}
        </span>
      </div>
      <details className="mt-1 text-sm">
        <summary className="cursor-pointer text-muted">Шалгуур тус бүрийн од</summary>
        <ul className="mt-1 grid gap-x-6 sm:grid-cols-2">
          {ratings.map((x) => (
            <li key={x.criterion.code} className="flex justify-between gap-2 border-b border-line py-0.5">
              <span>{x.criterion.name}</span>
              <Stars value={x.stars} size={12} />
            </li>
          ))}
        </ul>
      </details>
      <div className="mt-2 grid gap-2 text-[15px] sm:grid-cols-2">
        <div>
          <div className="text-sm font-semibold text-accent">Давуу тал</div>
          <p className="whitespace-pre-line">{r.pros}</p>
        </div>
        <div>
          <div className="text-sm font-semibold text-danger">Сул тал</div>
          <p className="whitespace-pre-line">{r.cons}</p>
        </div>
      </div>
      {r.response && (
        <div className="mt-3 border-l-4 border-line bg-soft px-3 py-2 text-sm">
          <div className="font-semibold">{companyName}-ийн хариу · {fmtDate(r.response.createdAt)}</div>
          <p className="whitespace-pre-line">{r.response.body}</p>
        </div>
      )}
      {children}
    </article>
  );
}
