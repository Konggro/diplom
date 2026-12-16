"use client";
import { useState } from "react";

/** Нэрээ нууцлах (анхдагч) эсвэл харагдах нэрээр нийтлэх сонголт. */
export function AnonymityChoice({ defaultAnonymous = true, defaultName = "" }: { defaultAnonymous?: boolean; defaultName?: string }) {
  const [anon, setAnon] = useState(defaultAnonymous);
  return (
    <fieldset>
      <legend className="label">Нийтлэх хэлбэр</legend>
      <div className="flex flex-wrap gap-4 text-[15px]">
        <label className="flex items-center gap-2">
          <input type="radio" name="anonymous" value="yes" checked={anon} onChange={() => setAnon(true)} className="accent-[var(--color-accent)]" />
          Нэрээ нууцлах
        </label>
        <label className="flex items-center gap-2">
          <input type="radio" name="anonymous" value="no" checked={!anon} onChange={() => setAnon(false)} className="accent-[var(--color-accent)]" />
          Нэрээ харуулах
        </label>
      </div>
      {!anon && (
        <div className="mt-2 max-w-xs">
          <label className="label" htmlFor="displayName">Харагдах нэр</label>
          <input id="displayName" name="displayName" className="input" defaultValue={defaultName} maxLength={40} required />
          <p className="hint mt-1">Утасны дугаар тань хэзээ ч харагдахгүй.</p>
        </div>
      )}
    </fieldset>
  );
}
