"use client";
import { useActionState, useMemo, useState } from "react";
import { ahp } from "@/lib/scoring/ahp";
import { saveCriteria } from "@/app/actions/admin";
import { SubmitButton } from "@/components/submit-button";

// Саатигийн 1–9 хуваарь (завсрын 2, 4, 6, 8 утгатай): мөрийн шалгуур баганын шалгуураас хэр чухал вэ
const SCALE = [1 / 9, 1 / 8, 1 / 7, 1 / 6, 1 / 5, 1 / 4, 1 / 3, 1 / 2, 1, 2, 3, 4, 5, 6, 7, 8, 9];
const label = (v: number) => (v >= 1 ? String(Math.round(v)) : `1/${Math.round(1 / v)}`);
const nearest = (v: number) => SCALE.reduce((a, b) => (Math.abs(Math.log(b / v)) < Math.abs(Math.log(a / v)) ? b : a));

type C = { code: string; name: string; weight: number; pairwise: number[] | null };

export function CriteriaEditor({ criteria }: { criteria: C[] }) {
  const n = criteria.length;
  // Хадгалсан матрицаар эхлүүлнэ
  const [m, setM] = useState<number[][]>(() =>
    criteria.map((c, i) => (c.pairwise && c.pairwise.length === n ? c.pairwise : criteria.map((_, j) => (i === j ? 1 : 1)))),
  );
  const [state, action] = useActionState(saveCriteria, {});
  const res = useMemo(() => {
    try {
      return ahp(m);
    } catch {
      return null;
    }
  }, [m]);

  const set = (i: number, j: number, v: number) =>
    setM((prev) => prev.map((row, r) => row.map((x, c) => (r === i && c === j ? v : r === j && c === i ? 1 / v : x))));

  return (
    <form action={action} className="space-y-4">
      <p className="hint">
        Мөрийн шалгуур баганын шалгуураас хэр чухал болохыг Саатигийн 1–9 хуваариар сонгоно (1 = адил, 3 = арай чухал, 5 = илүү чухал, 7 = нэлээд
        илүү, 9 = туйлын илүү; 2, 4, 6, 8 нь завсрын утга). Анхдагч матрицыг олон улсын судалгаанд тулгуурлан тогтоосон. Доод хагас автоматаар урвуу утгаар бөглөгдөнө. CR &lt; 0.1 үед л хадгална.
      </p>
      {m.some((row) => row.some((v) => Math.abs(nearest(v) - v) > 1e-6)) && (
        <p className="notice notice-warn">
          Одоогийн матриц Саатигийн хуваарьт ороогүй бутархай утгатай. Нүдийг өөрчлөх хүртэл тэр утга хэвээр тооцогдоно; сонголтод хамгийн
          ойр утга харагдаж байна.
        </p>
      )}
      <div className="overflow-x-auto">
        <table className="table w-auto">
          <thead>
            <tr>
              <th></th>
              {criteria.map((c) => <th key={c.code} className="text-center" title={c.name}>{c.code}</th>)}
              <th className="text-right">Шинэ жин</th>
              <th className="text-right">Одоогийн</th>
            </tr>
          </thead>
          <tbody>
            {criteria.map((c, i) => (
              <tr key={c.code}>
                <td className="whitespace-nowrap"><b>{c.code}</b> {c.name}</td>
                {criteria.map((_, j) => (
                  <td key={j} className="px-1 text-center">
                    {i === j ? (
                      <span className="text-muted">1</span>
                    ) : j > i ? (
                      <select
                        aria-label={`${c.code} ба ${criteria[j].code}`}
                        className="rounded border border-line px-1 py-0.5 text-sm"
                        value={String(SCALE.indexOf(nearest(m[i][j])))}
                        onChange={(e) => set(i, j, SCALE[Number(e.target.value)])}
                      >
                        {SCALE.map((v, k) => <option key={k} value={k}>{label(v)}</option>)}
                      </select>
                    ) : (
                      <span className="text-sm text-muted">{m[i][j] >= 1 ? m[i][j].toFixed(2).replace(/\.00$/, "") : m[i][j].toFixed(2)}</span>
                    )}
                  </td>
                ))}
                <td className="text-right font-semibold">{res ? `${(res.weights[i] * 100).toFixed(1)}%` : "—"}</td>
                <td className="text-right text-muted">{(c.weight * 100).toFixed(1)}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="flex flex-wrap items-center gap-3">
        <span className={`notice ${res?.consistent ? "notice-ok" : "notice-error"}`}>
          CR = {res ? res.cr.toFixed(4) : "—"} {res?.consistent ? "(нийцтэй)" : "(нийцгүй, ≥ 0.1)"}
        </span>
        <span className="text-sm text-muted">Жишиг цэг: идеал A⁺ = 5, анти-идеал A⁻ = 1 (тогтмол)</span>
      </div>
      <input type="hidden" name="matrix" value={JSON.stringify(m)} />
      {state.error && <p className="notice notice-error">{state.error}</p>}
      {state.ok && <p className="notice notice-ok">{state.ok}</p>}
      <SubmitButton disabled={!res?.consistent} pendingText="Бүх оноог дахин тооцож байна...">Хадгалах, оноо дахин тооцох</SubmitButton>
    </form>
  );
}
