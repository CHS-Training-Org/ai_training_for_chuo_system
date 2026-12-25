/**
 * Server Actions: statistics.ts のユニットテスト
 * MSW で /api/backend/statistics/resources をスタブし、Next.js サーバーモジュールはモック。
 */
import { describe, it, expect, vi } from "vitest";
import { http, HttpResponse } from "msw";
import { server } from "../../msw/server";
import { ApiClientError } from "@/lib/api-client";

vi.mock("next/navigation", () => ({
  redirect: vi.fn(),
}));
vi.mock("next/headers", () => ({
  headers: vi.fn().mockResolvedValue(new Headers()),
}));
vi.mock("@/lib/session", () => ({
  getSession: vi.fn().mockResolvedValue({ session: { accessToken: "test-token" } }),
  getAccessToken: vi.fn().mockResolvedValue("test-token"),
}));

const { getResourceUsageAction } = await import("@/server/actions/statistics");

const USAGE = [
  {
    resourceId: "550e8400-e29b-41d4-a716-446655440020",
    resourceName: "会議室A",
    category: "ROOM",
    isActive: true,
    reservationCount: 3,
    totalMinutes: 300,
  },
  {
    resourceId: "550e8400-e29b-41d4-a716-446655440021",
    resourceName: "プロジェクター1",
    category: "EQUIPMENT",
    isActive: false,
    reservationCount: 0,
    totalMinutes: 0,
  },
];

describe("getResourceUsageAction", () => {
  it("from・to をクエリパラメータとして BE に渡し、利用実績の配列を返す", async () => {
    let requestedUrl: URL | undefined;
    server.use(
      http.get("/api/backend/statistics/resources", ({ request }) => {
        requestedUrl = new URL(request.url);
        return HttpResponse.json(USAGE);
      }),
    );

    const result = await getResourceUsageAction("2026-12-01T00:00", "2027-01-01T00:00");

    expect(requestedUrl?.searchParams.get("from")).toBe("2026-12-01T00:00");
    expect(requestedUrl?.searchParams.get("to")).toBe("2027-01-01T00:00");
    expect(result).toEqual(USAGE);
  });

  it("レスポンスがスキーマに合わなければ例外になる（Zod 検証）", async () => {
    server.use(
      http.get("/api/backend/statistics/resources", () =>
        HttpResponse.json([{ ...USAGE[0], totalMinutes: "300" }]),
      ),
    );

    await expect(getResourceUsageAction("2026-12-01T00:00", "2027-01-01T00:00")).rejects.toThrow();
  });

  it("BE が 400 を返したら ApiClientError（status 400）を投げる", async () => {
    server.use(
      http.get("/api/backend/statistics/resources", () =>
        HttpResponse.json(
          { code: "VALIDATION_ERROR", message: "from は to より前の日時を指定してください。" },
          { status: 400 },
        ),
      ),
    );

    const error = await getResourceUsageAction("2027-01-01T00:00", "2026-12-01T00:00").catch(
      (e: unknown) => e,
    );
    expect(error).toBeInstanceOf(ApiClientError);
    expect((error as ApiClientError).status).toBe(400);
    expect((error as ApiClientError).code).toBe("VALIDATION_ERROR");
  });
});
