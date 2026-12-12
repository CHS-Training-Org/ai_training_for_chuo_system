/**
 * Route Handler（GET /api/admin/reports/reservations）の単体テスト
 * backend の CSV を BOM ごと中継すること、エラーをステータスごと返すことを確認する。
 */
import { describe, it, expect, vi } from "vitest";
import { http, HttpResponse } from "msw";
import { server } from "../msw/server";

vi.mock("@/lib/session", () => ({
  getAccessToken: vi.fn().mockResolvedValue("test-token"),
}));

const { GET } = await import("@/app/api/admin/reports/reservations/route");

const CSV_PATH = "/api/backend/reports/reservations/csv";

function call(query = ""): Promise<Response> {
  return GET(new Request(`http://localhost/api/admin/reports/reservations${query}`));
}

describe("GET /api/admin/reports/reservations", () => {
  it("backend の CSV を、BOM・Content-Type・Content-Disposition ごと返す", async () => {
    const bytes = new Uint8Array([0xef, 0xbb, 0xbf, ...new TextEncoder().encode("予約ID\r\n")]);
    server.use(
      http.get(CSV_PATH, () => {
        return new HttpResponse(bytes, {
          status: 200,
          headers: {
            "Content-Type": "text/csv; charset=UTF-8",
            "Content-Disposition": 'attachment; filename="reservations_20261212.csv"',
          },
        });
      }),
    );

    const res = await call();
    const received = new Uint8Array(await res.arrayBuffer());

    expect(res.status).toBe(200);
    expect(Array.from(received.slice(0, 3))).toEqual([0xef, 0xbb, 0xbf]);
    expect(res.headers.get("Content-Type")).toContain("text/csv");
    expect(res.headers.get("Content-Disposition")).toBe(
      'attachment; filename="reservations_20261212.csv"',
    );
    expect(res.headers.get("Cache-Control")).toBe("no-store");
  });

  it("JWT を Authorization ヘッダで backend に渡す", async () => {
    let authorization: string | null = null;
    server.use(
      http.get(CSV_PATH, ({ request }) => {
        authorization = request.headers.get("Authorization");
        return new HttpResponse("", { status: 200 });
      }),
    );

    await call();

    expect(authorization).toBe("Bearer test-token");
  });

  it("from / to / status（複数）を backend に渡し、それ以外のクエリは渡さない", async () => {
    let requested: URL | undefined;
    server.use(
      http.get(CSV_PATH, ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse("", { status: 200 });
      }),
    );

    await call("?from=2026-12-01&to=2026-12-31&status=PENDING&status=APPROVED&evil=1");

    expect(requested?.searchParams.get("from")).toBe("2026-12-01");
    expect(requested?.searchParams.get("to")).toBe("2026-12-31");
    expect(requested?.searchParams.getAll("status")).toEqual(["PENDING", "APPROVED"]);
    expect(requested?.searchParams.has("evil")).toBe(false);
  });

  it("空の値のクエリは backend に渡さない", async () => {
    let requested: URL | undefined;
    server.use(
      http.get(CSV_PATH, ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse("", { status: 200 });
      }),
    );

    await call("?from=&to=&status=");

    expect(Array.from(requested?.searchParams.keys() ?? [])).toEqual([]);
  });

  it("backend が 403 のときは、同じステータスと JSON のエラーを返す", async () => {
    server.use(
      http.get(CSV_PATH, () => {
        return HttpResponse.json(
          { code: "FORBIDDEN", message: "権限がありません" },
          { status: 403 },
        );
      }),
    );

    const res = await call();

    expect(res.status).toBe(403);
    expect(await res.json()).toEqual({ code: "FORBIDDEN", message: "権限がありません" });
  });

  it("backend が 400 のときは、同じステータスと JSON のエラーを返す", async () => {
    server.use(
      http.get(CSV_PATH, () => {
        return HttpResponse.json(
          { code: "VALIDATION_ERROR", message: "不正です" },
          { status: 400 },
        );
      }),
    );

    const res = await call("?from=2026-12-31&to=2026-12-01");

    expect(res.status).toBe(400);
    expect(await res.json()).toMatchObject({ code: "VALIDATION_ERROR" });
  });
});
