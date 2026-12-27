"use client";
import { useActionState } from "react";
import { loginAction, type LoginState } from "@/app/actions/auth";
import { SubmitButton } from "@/components/submit-button";

export function LoginForm({ next }: { next: string }) {
  const [state, action] = useActionState<LoginState, FormData>(loginAction, { step: "phone", next });

  if (state.step === "phone")
    return (
      <form action={action} className="space-y-4">
        <input type="hidden" name="next" value={next} />
        <div>
          <label className="label" htmlFor="phone">Утасны дугаар</label>
          <div className="flex">
            <span className="inline-flex items-center rounded-l-xl border border-r-0 border-[#d6d9de] bg-soft px-3 text-muted">+976</span>
            <input id="phone" name="phone" inputMode="numeric" autoComplete="tel-national" maxLength={11} placeholder="99112233" className="input rounded-l-none" required autoFocus defaultValue={state.phone} />
          </div>
        </div>
        {state.error && <p className="notice notice-error">{state.error}</p>}
        <SubmitButton className="btn btn-primary w-full">Код авах</SubmitButton>
      </form>
    );

  return (
    <form action={action} className="space-y-4">
      <input type="hidden" name="next" value={next} />
      <p className="text-[15px]">
        <b>{state.phone}</b> дугаар руу 6 оронтой код илгээлээ. Код 5 минут хүчинтэй.
      </p>
      {state.devCode && (
        <p className="notice notice-warn">Хөгжүүлэлтийн горим (SMS илгээгээгүй): код <b>{state.devCode}</b></p>
      )}
      <div>
        <label className="label" htmlFor="code">SMS код</label>
        <input id="code" name="code" inputMode="numeric" autoComplete="one-time-code" maxLength={6} pattern="\d{6}" className="input text-center text-lg tracking-[0.4em]" required autoFocus />
      </div>
      {state.error && <p className="notice notice-error">{state.error}</p>}
      <SubmitButton className="btn btn-primary w-full">Нэвтрэх</SubmitButton>
      <div className="flex justify-between text-sm">
        <button name="intent" value="back" className="cursor-pointer text-accent" formNoValidate>Дугаар солих</button>
        <button name="intent" value="resend" className="cursor-pointer text-accent" formNoValidate>Код дахин авах</button>
      </div>
    </form>
  );
}
