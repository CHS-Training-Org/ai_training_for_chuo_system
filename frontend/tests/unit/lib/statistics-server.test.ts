/**
 * 利用実績画面のサーバー側ロジックのテスト（400 ならメッセージ、400 以外は投げ直す）
 */
import { describe, it, expect, vi } from "vitest";
import { ApiClientError } from "@/lib/api-client";
import { INVALID_PERIOD_MESSAGE, loadUsage } from "@/lib/statistics-server";
import type { ResourceUsageResponse } from "@/lib/types/api";

describe("loadUsage", () => {
  const period = { from: "2026-12-01T00:00", to: "2027-01-01T00:00" };
  const row: ResourceUsageResponse = {
    resourceId: "r1",
    resourceName: "会議室A",
    category: "ROOM",
    isActive: true,
    reservationCount: 2,
    totalMinutes: 90,
  };

  it("成功したらデータを返し、期間を Server Action に渡す", async () => {
    const fetchUsage = vi.fn().mockResolvedValue([row]);
    await expect(loadUsage(fetchUsage, period)).resolves.toEqual({
      usage: [row],
      errorMessage: null,
    });
    expect(fetchUsage).toHaveBeenCalledWith(period.from, period.to);
  });

  it("400 ならデータなしでメッセージを返す", async () => {
    const fetchUsage = vi
      .fn()
      .mockRejectedValue(new ApiClientError("VALIDATION_ERROR", "bad", 400));
    await expect(loadUsage(fetchUsage, period)).resolves.toEqual({
      usage: null,
      errorMessage: INVALID_PERIOD_MESSAGE,
    });
  });

  it("400 以外の ApiClientError は投げ直す", async () => {
    const err = new ApiClientError("INTERNAL", "boom", 500);
    await expect(loadUsage(vi.fn().mockRejectedValue(err), period)).rejects.toBe(err);
  });

  it("ApiClientError 以外のエラーも投げ直す", async () => {
    const err = new Error("network");
    await expect(loadUsage(vi.fn().mockRejectedValue(err), period)).rejects.toBe(err);
  });
});
