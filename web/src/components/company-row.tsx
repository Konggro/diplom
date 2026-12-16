import Link from "next/link";
import type { Company as Row } from "@/lib/types";
import { CompanyLogo, ScoreBadge } from "./ui";
import { CompareToggle } from "./compare";

export function CompanyRow({ c }: { c: Row }) {
  return (
    <li className="flex items-center gap-4 border-b border-line py-3 last:border-0">
      <CompanyLogo name={c.name} url={c.logoUrl} />
      <div className="min-w-0 flex-1">
        <Link href={`/companies/${c.slug}`} className="text-[16px] font-semibold">
          {c.name}
        </Link>
        {c.isVerified && <span className="tag ml-2" title="Компанийн төлөөлөгч баталгаажсан">Баталгаажсан</span>}
        <div className="text-sm text-muted">
          {c.industry} · {c.location}
          {c.size ? ` · ${c.size} ажилтан` : ""}
        </div>
      </div>
      <div className="hidden text-right text-sm text-muted sm:block">
        {c.reviewCount} үнэлгээ
        <div><CompareToggle slug={c.slug} name={c.name} /></div>
      </div>
      <ScoreBadge score={c.overallScore} />
    </li>
  );
}
