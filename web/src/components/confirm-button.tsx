"use client";

/** Устгах зэрэг буцаах боломжгүй үйлдлийн өмнө баталгаажуулалт асууна. */
export function ConfirmButton({ message, children, className = "cursor-pointer text-danger hover:underline" }: { message: string; children: React.ReactNode; className?: string }) {
  return (
    <button
      className={className}
      onClick={(e) => {
        if (!confirm(message)) e.preventDefault();
      }}
    >
      {children}
    </button>
  );
}
