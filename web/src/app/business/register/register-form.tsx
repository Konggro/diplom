"use client";
import { useActionState, useState } from "react";
import Link from "next/link";
import { registerCompany, type RegisterState } from "@/app/actions/business";
import { SubmitButton } from "@/components/submit-button";

type Props = {
  claim: { id: string; name: string; industry: string; location: string } | null;
  industries: string[];
  locations: string[];
  defaultName: string;
};

export function RegisterForm({ claim, industries, locations, defaultName }: Props) {
  const [state, action] = useActionState<RegisterState, FormData>(registerCompany, { step: "form" });
  const [docType, setDocType] = useState<"ID_CARD" | "POWER_OF_ATTORNEY">("ID_CARD");

  if (state.step === "done")
    return (
      <div className="notice notice-ok space-y-1 text-[15px]">
        <p className="font-semibold">Хүсэлт админд илгээгдлээ.</p>
        <p>Админ баримтыг шалгаж шийдвэр гаргасны дараа энэ хуудсанд төлөв харагдана. Баримтын файлууд шийдвэрийн дараа устгагдана.</p>
        <p><Link href="/business/register">Хүсэлтийн төлөв харах</Link></p>
      </div>
    );

  if (state.step === "code")
    return (
      <form action={action} className="box max-w-md space-y-3 p-5">
        <p><b>{state.email}</b> хаяг руу 6 оронтой баталгаажуулах код илгээлээ.</p>
        {state.devCode && <p className="notice notice-warn">Хөгжүүлэлтийн горим (и-мэйл илгээгээгүй): код <b>{state.devCode}</b></p>}
        <label className="label" htmlFor="code">Баталгаажуулах код</label>
        <input id="code" name="code" inputMode="numeric" maxLength={6} className="input" required autoFocus />
        {state.error && <p className="notice notice-error">{state.error}</p>}
        <SubmitButton>Баталгаажуулах</SubmitButton>
      </form>
    );

  return (
    <form action={action} className="space-y-6">
      {state.error && <p className="notice notice-error" role="alert">{state.error}</p>}
      {claim && <input type="hidden" name="companyId" value={claim.id} />}

      <section className="box space-y-4 p-5">
        <h2 className="text-base">1. Компанийн мэдээлэл</h2>
        {claim ? (
          <p className="text-[15px]">
            <b>{claim.name}</b> · {claim.industry} · {claim.location}
          </p>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label" htmlFor="companyName">Компанийн нэр</label>
              <input id="companyName" name="companyName" className="input" required defaultValue={defaultName} />
            </div>
            <div>
              <label className="label" htmlFor="industry">Салбар</label>
              <select id="industry" name="industry" className="select" required defaultValue="">
                <option value="" disabled>Сонгох</option>
                {industries.map((i) => <option key={i}>{i}</option>)}
              </select>
            </div>
            <div>
              <label className="label" htmlFor="location">Байршил</label>
              <select id="location" name="location" className="select" required defaultValue="Улаанбаатар">
                {locations.map((i) => <option key={i}>{i}</option>)}
              </select>
            </div>
          </div>
        )}
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="registerNumber">Регистрийн дугаар</label>
            <input id="registerNumber" name="registerNumber" inputMode="numeric" maxLength={7} className="input" required placeholder="1234567" />
          </div>
          <div>
            <label className="label" htmlFor="website">Вэб хаяг (заавал биш)</label>
            <input id="website" name="website" type="url" className="input" placeholder="https://" />
          </div>
        </div>
      </section>

      <section className="box space-y-4 p-5">
        <h2 className="text-base">2. Улсын бүртгэлийн лавлагаа</h2>
        <p className="hint">e-Mongolia-гаас авсан, сүүлийн 30 хоногт гаргасан лавлагаа. PDF, JPG эсвэл PNG, 5MB хүртэл.</p>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="registryIssuedAt">Лавлагаа гаргасан огноо</label>
            <input id="registryIssuedAt" name="registryIssuedAt" type="date" className="input" required />
          </div>
          <div>
            <label className="label" htmlFor="registryDoc">Лавлагааны файл</label>
            <input id="registryDoc" name="registryDoc" type="file" accept=".pdf,.jpg,.jpeg,.png" className="input py-1.5" required />
          </div>
        </div>
      </section>

      <section className="box space-y-4 p-5">
        <h2 className="text-base">3. Компанийг төлөөлөх эрх</h2>
        <div className="space-y-2 text-[15px]">
          <label className="flex items-start gap-2">
            <input type="radio" name="authDocType" value="ID_CARD" checked={docType === "ID_CARD"} onChange={() => setDocType("ID_CARD")} className="mt-1 accent-[var(--color-accent)]" />
            Би лавлагаанд нэр бүхий гүйцэтгэх захирал. Иргэний үнэмлэхээ хавсаргана.
          </label>
          <label className="flex items-start gap-2">
            <input type="radio" name="authDocType" value="POWER_OF_ATTORNEY" checked={docType === "POWER_OF_ATTORNEY"} onChange={() => setDocType("POWER_OF_ATTORNEY")} className="mt-1 accent-[var(--color-accent)]" />
            Захирлын гарын үсэг, байгууллагын тамгатай итгэмжлэл хавсаргана.
          </label>
        </div>
        <div className="max-w-sm">
          <label className="label" htmlFor="authDoc">{docType === "ID_CARD" ? "Иргэний үнэмлэх" : "Итгэмжлэл"}</label>
          <input id="authDoc" name="authDoc" type="file" accept=".pdf,.jpg,.jpeg,.png" className="input py-1.5" required />
        </div>
      </section>

      <section className="box space-y-4 p-5">
        <h2 className="text-base">4. Албан ёсны и-мэйл</h2>
        <div className="max-w-sm">
          <label className="label" htmlFor="officialEmail">Компанийн домэйнтэй и-мэйл</label>
          <input id="officialEmail" name="officialEmail" type="email" className="input" required placeholder="hr@company.mn" />
          <p className="hint mt-1">Энэ хаяг руу баталгаажуулах код илгээнэ.</p>
        </div>
      </section>

      <p className="hint">Компани үнэлгээг устгах, засах эрхгүй, зөвхөн нээлттэй хариу бичнэ. Баримт бичгийг админ шийдвэр гаргасны дараа устгана.</p>
      <SubmitButton>Хүсэлт илгээх</SubmitButton>
    </form>
  );
}
