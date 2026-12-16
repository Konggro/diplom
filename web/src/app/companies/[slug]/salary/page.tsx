import { salaryContext } from "@/lib/contrib";
import { submitSalary } from "@/app/actions/contribute";
import { ActionForm } from "@/components/action-form";
import { SubmitButton } from "@/components/submit-button";
import { Field, FormHeader, YearNotice } from "@/components/form-bits";
import { CONTRACT_TYPE_LABEL, EXPERIENCE_RANGES, JOB_CATEGORIES } from "@/lib/constants";

export const metadata = { title: "Цалин оруулах" };

export default async function SalaryFormPage({ params, searchParams }: { params: Promise<{ slug: string }>; searchParams: Promise<{ edit?: string }> }) {
  const [{ slug }, { edit }] = await Promise.all([params, searchParams]);
  const { company, existing: e, thisYear } = await salaryContext(slug, edit);

  return (
    <div className="mx-auto max-w-2xl">
      <FormHeader title={e ? "Цалингийн мэдээлэл засах" : "Цалин, гэрээний нөхцөл оруулах"} company={company.name} slug={company.slug}>
        <p className="hint">Цалингийн мэдээлэл <b>үргэлж нэрээ нууцалсан</b>. Ангилалд 5 ба түүнээс олон мэдээлэл цугларсны дараа л статистик харагдана.</p>
      </FormHeader>
      <YearNotice date={thisYear} />
      <ActionForm action={submitSalary} className="mt-4 space-y-5">
        <input type="hidden" name="slug" value={company.slug} />
        {e && <input type="hidden" name="editId" value={e.id} />}
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Албан тушаалын ангилал" htmlFor="jobCategory">
            <select id="jobCategory" name="jobCategory" className="select" required defaultValue={e?.jobCategory ?? ""}>
              <option value="" disabled>Сонгох</option>
              {JOB_CATEGORIES.map((j) => <option key={j}>{j}</option>)}
            </select>
          </Field>
          <Field label="Ажлын туршлага" htmlFor="experience">
            <select id="experience" name="experience" className="select" required defaultValue={e?.experience ?? ""}>
              <option value="" disabled>Сонгох</option>
              {EXPERIENCE_RANGES.map((j) => <option key={j}>{j}</option>)}
            </select>
          </Field>
          <Field label="Сарын цалин (₮, татвар суутгахаас өмнө)" htmlFor="monthlySalary">
            <input id="monthlySalary" name="monthlySalary" inputMode="numeric" className="input" required placeholder="1 800 000" defaultValue={e?.monthlySalary} />
          </Field>
          <Field label="Гэрээний төрөл" htmlFor="contractType">
            <select id="contractType" name="contractType" className="select" required defaultValue={e?.contractType ?? ""}>
              <option value="" disabled>Сонгох</option>
              {Object.entries(CONTRACT_TYPE_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
          </Field>
          <Field label="Гэрээний хугацаа (сар)" htmlFor="contractMonths" hint="Хугацаагүй бол хоосон үлдээнэ">
            <input id="contractMonths" name="contractMonths" type="number" min={0} max={120} className="input" defaultValue={e?.contractMonths ?? ""} />
          </Field>
          <Field label="Туршилтын хугацаа (сар)" htmlFor="probationMonths" hint="Туршилтын хугацаагүй бол хоосон">
            <input id="probationMonths" name="probationMonths" type="number" min={0} max={24} className="input" defaultValue={e?.probationMonths ?? ""} />
          </Field>
        </div>
        <fieldset>
          <legend className="label">Гэрээнд ажлаас гарахад торгууль төлөх заалт байсан уу?</legend>
          <div className="flex gap-4">
            <label className="flex items-center gap-2"><input type="radio" name="hasPenaltyClause" value="yes" defaultChecked={e?.hasPenaltyClause === true} className="accent-[var(--color-accent)]" /> Тийм</label>
            <label className="flex items-center gap-2"><input type="radio" name="hasPenaltyClause" value="no" defaultChecked={e ? !e.hasPenaltyClause : true} className="accent-[var(--color-accent)]" /> Үгүй</label>
          </div>
        </fieldset>
        <Field label="Ажлын байрны тодорхойлолтоос гадуурх үүрэг (заавал биш)" htmlFor="extraDuties">
          <textarea id="extraDuties" name="extraDuties" className="textarea min-h-16" maxLength={500} defaultValue={e?.extraDuties ?? ""} placeholder="Жишээ: амралтын өдөр агуулахын тооллогод оролцуулдаг" />
        </Field>
        <div className="border-t border-line pt-4">
          <SubmitButton>{e ? "Хадгалах" : "Илгээх"}</SubmitButton>
        </div>
      </ActionForm>
    </div>
  );
}
