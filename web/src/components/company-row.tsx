import Link from "next/link";
import type { Company as Row } from "@/lib/types";
import { CompanyLogo, ScoreBadge } from "./ui";
import { CompareToggle } from "./compare";

export function CompanyRow({ c }: { c: Row }) {
  return (
    <li className="group relative flex items-center gap-3 sm:gap-4 border-b border-line px-4 py-4 transition last:border-0 hover:bg-[#fafbfc] sm:px-5">
      <CompanyLogo name={c.name} url={c.logoUrl} />
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <Link href={`/companies/${c.slug}`} className="text-[16px] font-semibold text-ink no-underline group-hover:text-accent hover:no-underline">
            {c.name}
          </Link>
          {c.isVerified && <span className="tag tag-ok" title="Компанийн төлөөлөгч баталгаажсан">✓ Баталгаажсан</span>}
        </div>
        <div className="mt-0.5 text-sm text-muted">
          {c.industry} · {c.location}
          {c.size ? ` · ${c.size} ажилтан` : ""}
        </div>
      </div>
      <div className="hidden flex-col items-end gap-1 text-sm text-muted sm:flex">
        <span>{c.reviewCount} үнэлгээ</span>
        <CompareToggle slug={c.slug} name={c.name} />
      </div>
      <ScoreBadge score={c.overallScore} />
    </li>
  );
}
