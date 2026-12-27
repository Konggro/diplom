"use client";
import Link from "next/link";
import { useSyncExternalStore } from "react";

// Харьцуулах компаниудын сонголт (2–4) хөтчийн localStorage-д хадгалагдана.
type Item = { slug: string; name: string };
const KEY = "compare";
const listeners = new Set<() => void>();
let cache: { raw: string | null; items: Item[] } = { raw: null, items: [] };

function read(): Item[] {
  const raw = typeof window === "undefined" ? null : localStorage.getItem(KEY);
  if (raw !== cache.raw) {
    try {
      cache = { raw, items: raw ? JSON.parse(raw) : [] };
    } catch {
      cache = { raw, items: [] };
    }
  }
  return cache.items;
}
function write(items: Item[]) {
  localStorage.setItem(KEY, JSON.stringify(items));
  listeners.forEach((l) => l());
}
const subscribe = (l: () => void) => {
  listeners.add(l);
  window.addEventListener("storage", l);
  return () => {
    listeners.delete(l);
    window.removeEventListener("storage", l);
  };
};
const EMPTY: Item[] = [];
export const useCompare = () => useSyncExternalStore(subscribe, read, () => EMPTY);

export function CompareToggle({ slug, name }: { slug: string; name: string }) {
  const items = useCompare();
  const checked = items.some((i) => i.slug === slug);
  return (
    <label className="inline-flex cursor-pointer items-center gap-1.5 text-sm text-muted select-none">
      <input
        type="checkbox"
        className="h-4 w-4 accent-[var(--color-accent)]"
        checked={checked}
        onChange={() => {
          if (checked) write(items.filter((i) => i.slug !== slug));
          else if (items.length >= 4) alert("Хамгийн ихдээ 4 компани харьцуулна.");
          else write([...items, { slug, name }]);
        }}
      />
      Харьцуулах
    </label>
  );
}

export function CompareBar() {
  const items = useCompare();
  if (!items.length) return null;
  return (
    <div className="fixed inset-x-0 bottom-4 z-20 px-4">
      <div className="mx-auto flex max-w-4xl flex-wrap items-center gap-3 rounded-2xl border border-line bg-white/95 px-4 py-3 text-sm backdrop-blur" style={{ boxShadow: "var(--shadow-pop)" }}>
        <span className="font-semibold">Харьцуулах ({items.length}/4):</span>
        {items.map((i) => (
          <span key={i.slug} className="tag tag-ok">
            {i.name}{" "}
            <button className="ml-1 cursor-pointer" aria-label="Хасах" onClick={() => write(items.filter((x) => x.slug !== i.slug))}>
              ✕
            </button>
          </span>
        ))}
        <span className="flex-1" />
        <button className="cursor-pointer text-muted hover:text-ink" onClick={() => write([])}>Цэвэрлэх</button>
        {items.length >= 2 ? (
          <Link className="btn btn-primary btn-sm" href={`/compare?c=${items.map((i) => i.slug).join(",")}`}>
            Харьцуулалт харах
          </Link>
        ) : (
          <span className="text-muted">Дахиад 1 компани сонгоно уу</span>
        )}
      </div>
    </div>
  );
}
