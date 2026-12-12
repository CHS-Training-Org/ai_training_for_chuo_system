import { ApiClientError, createApiClient } from "@/lib/api-client";
import { getAccessToken } from "@/lib/session";

/**
 * 予約 CSV のダウンロード中継（api-spec.md §帳票出力 準拠）。
 *
 * ブラウザの `<a href download>` から呼ばれ、セッションの JWT を付けて backend の
 * `GET /api/reports/reservations/csv` を呼び、本文（BOM 付き UTF-8 のバイト列）とヘッダをそのまま返す。
 * `api-client` の JSON 前提の経路では BOM が失われるため、`getRaw` で生の Response を受け取る。
 *
 * 認可は backend が行う（ADMIN 以外は 403）。ここでは判定せず、backend のエラーをそのまま返す。
 */
export async function GET(request: Request): Promise<Response> {
  const { searchParams } = new URL(request.url);

  // 受け付けるクエリだけを backend に渡す
  const params: Record<string, string | string[]> = {};
  for (const key of ["from", "to"]) {
    const value = searchParams.get(key);
    if (value) params[key] = value;
  }
  const statuses = searchParams.getAll("status").filter(Boolean);
  if (statuses.length > 0) params.status = statuses;

  const client = createApiClient(getAccessToken);
  try {
    const upstream = await client.getRaw("/reports/reservations/csv", params);
    const headers = new Headers();
    headers.set("Content-Type", upstream.headers.get("Content-Type") ?? "text/csv; charset=UTF-8");
    const disposition = upstream.headers.get("Content-Disposition");
    if (disposition) headers.set("Content-Disposition", disposition);
    headers.set("Cache-Control", "no-store");
    return new Response(upstream.body, { status: 200, headers });
  } catch (e) {
    if (e instanceof ApiClientError) {
      return Response.json({ code: e.code, message: e.message }, { status: e.status });
    }
    throw e;
  }
}
