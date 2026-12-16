"use client";
import { useActionState } from "react";
import { deleteAccount, type DeleteState } from "@/app/actions/account";
import { SubmitButton } from "@/components/submit-button";

export function DeleteAccount() {
  const [state, action] = useActionState<DeleteState, FormData>(deleteAccount, { step: "phone" });
  return (
    <form action={action} className="space-y-3">
      {state.step === "phone" ? (
        <>
          <label className="label" htmlFor="del-phone">Баталгаажуулахын тулд утасны дугаараа оруулна уу</label>
          <div className="flex max-w-sm gap-2">
            <input id="del-phone" name="phone" inputMode="numeric" className="input" required placeholder="99112233" />
            <SubmitButton className="btn btn-danger">Код авах</SubmitButton>
          </div>
        </>
      ) : (
        <>
          {state.devCode && <p className="notice notice-warn">Хөгжүүлэлтийн горим: код <b>{state.devCode}</b></p>}
          <label className="label" htmlFor="del-code">SMS код</label>
          <div className="flex max-w-sm gap-2">
            <input id="del-code" name="code" inputMode="numeric" maxLength={6} className="input" required />
            <SubmitButton className="btn btn-danger">Бүртгэлээ бүрмөсөн устгах</SubmitButton>
          </div>
        </>
      )}
      {state.error && <p className="notice notice-error">{state.error}</p>}
    </form>
  );
}
