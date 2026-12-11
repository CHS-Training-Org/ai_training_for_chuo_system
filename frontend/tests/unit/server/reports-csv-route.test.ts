// @vitest-environment node
/**
 * Route Handler: /api/reports/reservations/csv のユニットテスト（BFF。TR-04）
 * MSW でバックエンド `GET /api/reports/reservations/csv` をスタブし、セッション取得はモックする。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { http, HttpResponse } from "msw";
import { NextRequest } from "next/server";
import { server } from "../msw/server";

const getAccessToken = vi.fn();
vi.mock("@/lib/session", () => ({
  getAccessToken: () => getAccessToken(),
}));

const { GET } = await import("@/app/api/reports/reservations/csv/route");

const BACKEND_URL = "http://localhost:8080/api/reports/reservations/csv";
const BOM = "﻿";
const CSV = `${BOM}予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態\r\n`;

function requestWith(query = ""): NextRequest {
  return new NextRequest(`http://localhost:3000/api/reports/reservations/csv${query}`);
}

/** バックエンドが受け取ったリクエストを記録しつつ CSV を返すスタブ。 */
function stubBackendCsv() {
  const received: { url: URL; authorization: string | null }[] = [];
  server.use(
    http.get(BACKEND_URL, ({ request }) => {
      received.push({
        url: new URL(request.url),
        authorization: request.headers.get("authorization"),
      });
      return new HttpResponse(CSV, {
        status: 200,
        headers: {
          "Content-Type": "text/csv;charset=UTF-8",
          "Content-Disposition": 'attachment; filename="reservations_20261211.csv"',
          "X-Internal": "must-not-leak",
        },
      });
    }),
  );
  return received;
}

describe("GET /api/reports/reservations/csv（BFF）", () => {
  beforeEach(() => {
    getAccessToken.mockReset();
    getAccessToken.mockResolvedValue("test-token");
  });

  it("トークンがないとき: 401 を返し、バックエンドを呼ばない", async () => {
    getAccessToken.mockResolvedValue(null);
    const received = stubBackendCsv();

    const res = await GET(requestWith());

    expect(res.status).toBe(401);
    expect(await res.json()).toMatchObject({ code: "UNAUTHORIZED" });
    expect(received).toHaveLength(0);
  });

  it("正常時: JWT を付けて BE を呼び、CSV 本文とヘッダを返す", async () => {
    const received = stubBackendCsv();

    const res = await GET(requestWith());

    expect(res.status).toBe(200);
    expect(received[0].authorization).toBe("Bearer test-token");
    expect(res.headers.get("content-type")).toBe("text/csv;charset=UTF-8");
    expect(res.headers.get("content-disposition")).toBe(
      'attachment; filename="reservations_20261211.csv"',
    );
    expect(res.headers.get("cache-control")).toBe("no-store");
    // `Response.text()` は UTF-8 の BOM を取り除くため、バイト列で比較する（BOM を通すことが要件）。
    const bytes = new Uint8Array(await res.arrayBuffer());
    expect(Array.from(bytes.slice(0, 3))).toEqual([0xef, 0xbb, 0xbf]);
    expect(bytes).toEqual(new TextEncoder().encode(CSV));
  });

  it("from・to・status（複数）を BE に転送する", async () => {
    const received = stubBackendCsv();

    await GET(requestWith("?from=2026-12-01&to=2026-12-31&status=PENDING&status=APPROVED"));

    const q = received[0].url.searchParams;
    expect(q.get("from")).toBe("2026-12-01");
    expect(q.get("to")).toBe("2026-12-31");
    expect(q.getAll("status")).toEqual(["PENDING", "APPROVED"]);
  });

  it("空文字の from・to・status は未指定として捨てる（フォームの空欄）", async () => {
    const received = stubBackendCsv();

    await GET(requestWith("?from=&to=&status="));

    expect(received[0].url.search).toBe("");
  });

  it("許可外のクエリは転送しない", async () => {
    const received = stubBackendCsv();

    await GET(requestWith("?from=2026-12-01&page=3&size=5&admin=true"));

    const q = received[0].url.searchParams;
    expect([...q.keys()]).toEqual(["from"]);
  });

  it("BE のレスポンスヘッダのうち、Content-Type と Content-Disposition 以外は引き継がない", async () => {
    stubBackendCsv();

    const res = await GET(requestWith());

    expect(res.headers.get("x-internal")).toBeNull();
  });

  it("BE が 403 のとき: ステータスと JSON 本文をそのまま返す", async () => {
    server.use(
      http.get(BACKEND_URL, () =>
        HttpResponse.json({ code: "FORBIDDEN", message: "権限がありません。" }, { status: 403 }),
      ),
    );

    const res = await GET(requestWith());

    expect(res.status).toBe(403);
    expect(res.headers.get("content-type")).toContain("application/json");
    expect(res.headers.get("content-disposition")).toBeNull();
    expect(await res.json()).toEqual({ code: "FORBIDDEN", message: "権限がありません。" });
  });

  it("BE が 400 のとき: ステータスと本文をそのまま返す", async () => {
    server.use(
      http.get(BACKEND_URL, () =>
        HttpResponse.json(
          { code: "VALIDATION_ERROR", message: "from は to 以前の日付を指定してください" },
          { status: 400 },
        ),
      ),
    );

    const res = await GET(requestWith("?from=2026-12-31&to=2026-12-01"));

    expect(res.status).toBe(400);
    expect(await res.json()).toMatchObject({ code: "VALIDATION_ERROR" });
  });

  it("BE に接続できないとき: 502 を返す", async () => {
    server.use(http.get(BACKEND_URL, () => HttpResponse.error()));

    const res = await GET(requestWith());

    expect(res.status).toBe(502);
    expect(await res.json()).toMatchObject({ code: "BAD_GATEWAY" });
  });
});
