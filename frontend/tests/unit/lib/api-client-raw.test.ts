/**
 * api-client の getRaw（生の Response を返す経路）の単体テスト
 * CSV の BOM を失わないこと、非 2xx で ApiClientError をスローすることを確認する。
 */
import { describe, it, expect } from "vitest";
import { http, HttpResponse } from "msw";
import { server } from "../msw/server";
import { ApiClientError, createApiClient } from "@/lib/api-client";

describe("getRaw", () => {
  it("本文のバイト列を、BOM を含めてそのまま取得できる", async () => {
    const bytes = new Uint8Array([0xef, 0xbb, 0xbf, ...new TextEncoder().encode("予約ID\r\n")]);
    server.use(
      http.get("/api/backend/reports/reservations/csv", () => {
        return new HttpResponse(bytes, {
          status: 200,
          headers: { "Content-Type": "text/csv; charset=UTF-8" },
        });
      }),
    );

    const res = await createApiClient(async () => "t").getRaw("/reports/reservations/csv");
    const received = new Uint8Array(await res.arrayBuffer());

    expect(Array.from(received.slice(0, 3))).toEqual([0xef, 0xbb, 0xbf]);
    expect(res.headers.get("Content-Type")).toContain("text/csv");
  });

  it("params を繰り返しキー付きでクエリに渡す", async () => {
    let requested: URL | undefined;
    server.use(
      http.get("/api/backend/reports/reservations/csv", ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse("", { status: 200 });
      }),
    );

    await createApiClient(async () => "t").getRaw("/reports/reservations/csv", {
      from: "2026-12-01",
      status: ["PENDING", "APPROVED"],
    });

    expect(requested?.searchParams.get("from")).toBe("2026-12-01");
    expect(requested?.searchParams.getAll("status")).toEqual(["PENDING", "APPROVED"]);
  });

  it("403 のときは ApiClientError をスローする", async () => {
    server.use(
      http.get("/api/backend/reports/reservations/csv", () => {
        return HttpResponse.json(
          { code: "FORBIDDEN", message: "権限がありません" },
          { status: 403 },
        );
      }),
    );

    const promise = createApiClient(async () => "t").getRaw("/reports/reservations/csv");

    await expect(promise).rejects.toBeInstanceOf(ApiClientError);
    await expect(promise).rejects.toMatchObject({ code: "FORBIDDEN", status: 403 });
  });
});
