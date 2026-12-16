"use client";
import { useActionState } from "react";

type State = { error?: string; ok?: string };

/** Server action-тай маягт: алдааг маягтын дээр харуулна. */
export function ActionForm({
  action,
  children,
  className = "space-y-5",
}: {
  action: (state: State, form: FormData) => Promise<State>;
  children: React.ReactNode;
  className?: string;
}) {
  const [state, formAction] = useActionState(action, {});
  return (
    <form action={formAction} className={className}>
      {state.error && <p className="notice notice-error" role="alert">{state.error}</p>}
      {state.ok && <p className="notice notice-ok" role="status">{state.ok}</p>}
      {children}
    </form>
  );
}
