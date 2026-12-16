import Link from "next/link";
import { api } from "@/lib/api";
import type { Company, Review } from "@/lib/types";
import { requireRole } from "@/lib/session";
import { saveResponse, updateCompanyInfo } from "@/app/actions/business";
import { ActionForm } from "@/components/action-form";
import { SubmitButton } from "@/components/submit-button";
import { ReviewCard } from "@/components/review-card";
import { CompanyLogo, Empty, ScoreBadge, Tabs } from "@/components/ui";

export const metadata = { title: "Компанийн самбар" };

export default async function BusinessPage({ searchParams }: { searchParams: Promise<{ f?: string }> }) {
  const { f } = await searchParams;
  const user = await requireRole(["COMPANY_REP"], "/business");
  if (!user.companyId) return <p className="notice notice-error">Компани холбогдоогүй байна. Админтай холбогдоно уу.</p>;
  const filter = f === "unreplied" ? "unreplied" : "all";
  const { company, reviews, unanswered: unreplied } = await api<{ company: Company; reviews: Review[]; unanswered: number }>(
    `/api/business?unanswered=${filter === "unreplied"}`,
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-4">
        <CompanyLogo name={company.name} url={company.logoUrl} size={56} />
        <div className="flex-1">
          <h1>{company.name}</h1>
          <p className="text-muted">Компанийн самбар · <Link href={`/companies/${company.slug}`}>Нийтийн хуудас харах</Link></p>
        </div>
        <ScoreBadge score={company.overallScore} size="lg" />
        <div className="text-sm text-muted">{company.reviewCount} үнэлгээ<br />{unreplied} хариугүй</div>
      </div>

      <div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
        <section>
          <h2 className="mb-2">Үнэлгээнүүд</h2>
          <Tabs
            active={filter}
            items={[
              { key: "all", label: "Бүгд", href: "/business" },
              { key: "unreplied", label: `Хариугүй (${unreplied})`, href: "/business?f=unreplied" },
            ]}
          />
          <p className="hint my-2">Компани үнэлгээг устгах, засах эрхгүй. Хариу олон нийтэд харагдана. Хувийн мэдээлэл бичвэл нийтлэгдэхгүй.</p>
          <div className="box px-4">
            {reviews.length ? (
              reviews.map((r) => (
                <ReviewCard key={r.id} r={r} companyName={company.name}>
                  <details className="mt-2" open={!r.response && filter === "unreplied"}>
                    <summary className="cursor-pointer text-sm font-semibold text-accent">{r.response ? "Хариу засах" : "Хариу бичих"}</summary>
                    <ActionForm action={saveResponse} className="mt-2 space-y-2">
                      <input type="hidden" name="reviewId" value={r.id} />
                      <textarea name="body" className="textarea" required minLength={5} maxLength={2000} defaultValue={r.response?.body} aria-label="Хариу" />
                      <div className="flex gap-2">
                        <SubmitButton className="btn btn-primary btn-sm">Нийтлэх</SubmitButton>
                        {r.response && <SubmitButton className="btn btn-danger btn-sm" name="intent" value="delete" formNoValidate>Хариу устгах</SubmitButton>}
                      </div>
                    </ActionForm>
                  </details>
                </ReviewCard>
              ))
            ) : (
              <Empty>Үнэлгээ алга.</Empty>
            )}
          </div>
        </section>

        <aside>
          <h2 className="mb-2">Компанийн мэдээлэл</h2>
          <ActionForm action={updateCompanyInfo} className="box space-y-4 p-4">
            <p className="hint">Нэр, регистрийн дугаар, оноог өөрчлөх боломжгүй.</p>
            <div>
              <label className="label" htmlFor="description">Тайлбар</label>
              <textarea id="description" name="description" className="textarea min-h-32" maxLength={2000} defaultValue={company.description ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="website">Вэб хаяг</label>
              <input id="website" name="website" type="url" className="input" defaultValue={company.website ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="logo">Лого (JPG, PNG, WEBP, 1MB хүртэл)</label>
              <input id="logo" name="logo" type="file" accept="image/png,image/jpeg,image/webp" className="input py-1.5" />
            </div>
            <SubmitButton>Хадгалах</SubmitButton>
          </ActionForm>
        </aside>
      </div>
    </div>
  );
}
