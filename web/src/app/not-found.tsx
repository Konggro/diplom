import Link from "next/link";

export default function NotFound() {
  return (
    <div className="py-12 text-center">
      <h1 className="mb-2">Хуудас олдсонгүй</h1>
      <p className="mb-4 text-muted">Хаяг буруу эсвэл компани устгагдсан байж болно.</p>
      <Link href="/companies" className="btn">Компани хайх</Link>
    </div>
  );
}
