import { reviewContext } from "@/lib/contrib";
import { submitReview } from "@/app/actions/contribute";
import { ActionForm } from "@/components/action-form";
import { StarInput } from "@/components/star-input";
import { AnonymityChoice } from "@/components/anonymity";
import { SubmitButton } from "@/components/submit-button";
import { Field, FormHeader, YearNotice } from "@/components/form-bits";
import { JOB_CATEGORIES } from "@/lib/constants";

export const metadata = { title: "Үнэлгээ бичих" };

export default async function ReviewFormPage({ params, searchParams }: { params: Promise<{ slug: string }>; searchParams: Promise<{ edit?: string }> }) {
  const [{ slug }, { edit }] = await Promise.all([params, searchParams]);
  const { company, user, existing, thisYear, criteria } = await reviewContext(slug, edit);
  const stars = new Map(existing?.ratings.map((r) => [r.criterion.key, r.stars]));

  return (
    <div className="mx-auto max-w-2xl">
      <FormHeader title={existing ? "Үнэлгээ засах" : "Компанийг үнэлэх"} company={company.name} slug={company.slug}>
        <p className="hint">Ажиллаж байгаа эсвэл ажиллаж байсан компаниа 7 шалгуураар үнэлнэ. 3 минут орчим болно.</p>
      </FormHeader>
      <YearNotice date={thisYear} />
      <ActionForm action={submitReview} className="mt-4 space-y-6">
        <input type="hidden" name="slug" value={company.slug} />
        {existing && <input type="hidden" name="editId" value={existing.id} />}

        <section className="box px-4 py-2">
          <h2 className="pt-2 pb-1 text-base">Шалгуур бүрийг 1–5 одоор үнэлнэ үү</h2>
          {criteria.map((c) => (
            <StarInput key={c.id} name={`c_${c.key}`} label={c.name} defaultValue={stars.get(c.key) ?? 0} />
          ))}
        </section>

        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Албан тушаал" htmlFor="jobTitle">
            <input id="jobTitle" name="jobTitle" list="jobs" className="input" required maxLength={80} defaultValue={existing?.jobTitle} />
            <datalist id="jobs">{JOB_CATEGORIES.map((j) => <option key={j} value={j} />)}</datalist>
          </Field>
          <Field label="Ажлын байдал" htmlFor="employmentStatus">
            <select id="employmentStatus" name="employmentStatus" className="select" required defaultValue={existing?.employmentStatus ?? ""}>
              <option value="" disabled>Сонгох</option>
              <option value="CURRENT">Одоо ажиллаж байгаа</option>
              <option value="FORMER">Өмнө ажиллаж байсан</option>
            </select>
          </Field>
        </div>

        <Field label="Давуу тал" htmlFor="pros">
          <textarea id="pros" name="pros" className="textarea" required minLength={10} maxLength={3000} defaultValue={existing?.pros} placeholder="Юу нь сайн байсан бэ?" />
        </Field>
        <Field label="Сул тал" htmlFor="cons" hint="Хүний нэр, утас, регистрийн дугаар зэрэг хувийн мэдээлэл бичихгүй. Баримтгүй бодит мэдэгдэл (хэн нэгэн гэмт хэрэг үйлдсэн гэх мэт) бичвэл нийтлэгдэхгүй байж болно.">
          <textarea id="cons" name="cons" className="textarea" required minLength={10} maxLength={3000} defaultValue={existing?.cons} placeholder="Юуг сайжруулах хэрэгтэй вэ?" />
        </Field>

        <AnonymityChoice defaultAnonymous={existing?.isAnonymous ?? true} defaultName={user.displayName ?? ""} />

        <div className="flex items-center gap-3 border-t border-line pt-4">
          <SubmitButton>{existing ? "Хадгалах" : "Илгээх"}</SubmitButton>
          <span className="hint">Нийтлэхээс өмнө бичвэрийг автоматаар шалгана.</span>
        </div>
      </ActionForm>
    </div>
  );
}
