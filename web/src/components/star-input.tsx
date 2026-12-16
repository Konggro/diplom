"use client";
import { useState } from "react";

/** Нэг шалгуурын 1–5 од сонгох мөр. Гараар (сум, тоо) удирдаж болно. */
export function StarInput({ name, label, defaultValue = 0 }: { name: string; label: string; defaultValue?: number }) {
  const [value, setValue] = useState(defaultValue);
  const [hover, setHover] = useState(0);
  const shown = hover || value;
  const words = ["", "Маш муу", "Муу", "Дунд", "Сайн", "Маш сайн"];
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1 border-b border-line py-2 last:border-0">
      <span className="w-56 text-[15px]">{label}</span>
      <div role="radiogroup" aria-label={label} className="flex" onMouseLeave={() => setHover(0)}>
        {[1, 2, 3, 4, 5].map((i) => (
          <button
            key={i}
            type="button"
            role="radio"
            aria-checked={value === i}
            aria-label={`${i} од`}
            className="cursor-pointer p-0.5"
            onMouseEnter={() => setHover(i)}
            onClick={() => setValue(i)}
          >
            <svg width="26" height="26" viewBox="0 0 20 20" aria-hidden>
              <path
                d="M10 1.5l2.6 5.5 6 .7-4.5 4.1 1.2 5.9L10 14.8 4.7 17.7l1.2-5.9L1.4 7.7l6-.7z"
                fill={i <= shown ? "var(--color-star)" : "#d9dcda"}
              />
            </svg>
          </button>
        ))}
      </div>
      <span className="w-20 text-sm text-muted">{words[shown]}</span>
      <input type="hidden" name={name} value={value || ""} />
    </div>
  );
}
