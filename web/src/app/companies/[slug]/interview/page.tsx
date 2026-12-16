import { interviewContext } from "@/lib/contrib";
import { submitInterview } from "@/app/actions/contribute";
import { ActionForm } from "@/components/action-form";
import { SubmitButton } from "@/components/submit-button";
import { AnonymityChoice } from "@/components/anonymity";
import { Field, FormHeader, YearNotice } from "@/components/form-bits";
import { DIFFICULTY_LABEL, INTERVIEW_RESULT_LABEL } from "@/lib/constants";

export const metadata = { title: "Ярилцлагын туршлага" };

export default async function InterviewFormPage({ params, searchParams }: { params: Promise<{ slug: string }>; searchParams: Promise<{ edit?: string }> }) {
  const [{ slug }, { edit }] = await Promise.all([params, searchParams]);
  const { company, user, existing: e, thisYear } = await interviewContext(slug, edit);

  return (
    <div className="mx-auto max-w-2xl">
      <FormHeader title={e ? "Ярилцлагын туршлага засах" : "Ярилцлагын туршлага оруулах"} company={company.name} slug={company.slug} />
      <YearNotice date={thisYear} />
      <ActionForm action={submitInterview} className="mt-4 space-y-5">
        <input type="hidden" name="slug" value={company.slug} />
        {e && <input type="hidden" name="editId" value={e.id} />}
        <Field label="Ямар албан тушаалд орох гэсэн бэ?" htmlFor="position">
          <input id="position" name="position" className="input" required maxLength={80} defaultValue={e?.position} />
        </Field>
        <Field label="Ярилцлагын шатууд" htmlFor="stages" hint="Жишээ: Анкет → Тест → Удирдлагатай ярилцлага">
          <textarea id="stages" name="stages" className="textarea min-h-16" required maxLength={1000} defaultValue={e?.stages} />
        </Field>
        <Field label="Асуусан асуултууд" htmlFor="questions">
          <textarea id="questions" name="questions" className="textarea" required maxLength={3000} defaultValue={e?.questions} />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Хүндийн зэрэг" htmlFor="difficulty">
            <select id="difficulty" name="difficulty" className="select" required defaultValue={e?.difficulty ?? ""}>
              <option value="" disabled>Сонгох</option>
              {[1, 2, 3, 4, 5].map((d) => <option key={d} value={d}>{d} – {DIFFICULTY_LABEL[d]}</option>)}
            </select>
          </Field>
          <Field label="Үр дүн" htmlFor="result">
            <select id="result" name="result" className="select" required defaultValue={e?.result ?? ""}>
              <option value="" disabled>Сонгох</option>
              {Object.entries(INTERVIEW_RESULT_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
          </Field>
        </div>
        <AnonymityChoice defaultAnonymous={e?.isAnonymous ?? true} defaultName={user.displayName ?? ""} />
        <div className="border-t border-line pt-4">
          <SubmitButton>{e ? "Хадгалах" : "Илгээх"}</SubmitButton>
        </div>
      </ActionForm>
    </div>
  );
}
