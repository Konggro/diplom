import { API_URL, sessionToken } from "@/lib/api";

/** Байгууллагын хүсэлтийн баримтыг API-аас (зөвхөн админд) дамжуулж харуулна. */
export async function GET(req: Request) {
  const params = new URL(req.url).searchParams;
  const id = params.get("r");
  const which = params.get("w") === "auth" ? "auth" : "registry";
  if (!id || !/^[0-9a-f-]{36}$/i.test(id)) return new Response("Буруу хүсэлт", { status: 400 });
  const token = await sessionToken();
  if (!token) return new Response("Эрхгүй", { status: 403 });
  const res = await fetch(`${API_URL}/api/admin/requests/${id}/files/${which}`, { headers: { Authorization: `Bearer ${token}` }, cache: "no-store" });
  if (res.status === 401 || res.status === 403) return new Response("Эрхгүй", { status: 403 });
  if (!res.ok) return new Response("Файл олдсонгүй (шийдвэрийн дараа устгагдсан байж болно)", { status: 404 });
  return new Response(res.body, {
    headers: {
      "content-type": res.headers.get("content-type") ?? "application/octet-stream",
      "cache-control": "no-store",
      "content-disposition": "inline",
      "x-content-type-options": "nosniff",
    },
  });
}
