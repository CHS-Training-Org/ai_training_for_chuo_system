/**
 * 予約 CSV 帳票の BFF Route Handler（`GET /api/reports/reservations/csv`）。
 *
 * ブラウザのフォーム送信を受け、サーバー側で JWT を付けてバックエンドの同名エンドポイントを呼び、
 * CSV 本文と `Content-Disposition` をそのままブラウザに返す（api-spec.md §帳票出力）。
 *
 * - `api-client.ts` は JSON 専用のため使わない。`fetch` の本文はストリームのまま渡す（全体をメモリに読まない）。
 * - バックエンドへ転送するクエリは `from`・`to`・`status` のみ（ホワイトリスト）。空文字は未指定として捨てる。
 * - バックエンドのエラー（400 / 403 など）は、ステータスと本文（`{ code, message }`）をそのまま返す。
 * - 認可の真の防御線はバックエンドの `@PreAuthorize("hasRole('ADMIN')")`。
 */
import type { NextRequest } from "next/server";
import { getAccessToken } from "@/lib/session";

export const dynamic = "force-dynamic";

const BACKEND_PATH = "/api/reports/reservations/csv";

/** バックエンドのレスポンスから引き継ぐヘッダ。 */
const PASSTHROUGH_HEADERS = ["content-type", "content-disposition"] as const;

function jsonError(code: string, message: string, status: number): Response {
  return Response.json({ code, message }, { status, headers: { "Cache-Control": "no-store" } });
}

export async function GET(request: NextRequest): Promise<Response> {
  const token = await getAccessToken();
  if (!token) {
    return jsonError("UNAUTHORIZED", "認証が必要です。", 401);
  }

  const source = request.nextUrl.searchParams;
  const url = new URL(BACKEND_PATH, process.env.BACKEND_URL ?? "http://localhost:8080");
  for (const key of ["from", "to"]) {
    const value = source.get(key);
    if (value) url.searchParams.set(key, value);
  }
  for (const value of source.getAll("status")) {
    if (value) url.searchParams.append("status", value);
  }

  let upstream: Response;
  try {
    upstream = await fetch(url, {
      headers: { Authorization: `Bearer ${token}` },
      cache: "no-store",
    });
  } catch {
    return jsonError("BAD_GATEWAY", "バックエンドに接続できません。", 502);
  }

  const headers = new Headers({ "Cache-Control": "no-store" });
  for (const name of PASSTHROUGH_HEADERS) {
    const value = upstream.headers.get(name);
    if (value) headers.set(name, value);
  }
  return new Response(upstream.body, { status: upstream.status, headers });
}
