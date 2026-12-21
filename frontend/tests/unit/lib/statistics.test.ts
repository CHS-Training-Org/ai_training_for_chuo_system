/**
 * 利用実績画面の純関数のテスト
 * screen-spec.md §統計 /admin/statistics（当月の初期値は Asia/Tokyo 基準）準拠。
 */
import { describe, it, expect } from "vitest";
import { currentMonthRangeTokyo, minutesToHours } from "@/lib/statistics";

describe("currentMonthRangeTokyo", () => {
  it("UTC では前月でも、日本時間で月が替わっていれば日本時間の月を返す（US-01）", () => {
    // UTC 2026-11-30T16:00Z = 日本時間 2026-12-01 01:00
    expect(currentMonthRangeTokyo(new Date("2026-11-30T16:00:00Z"))).toEqual({
      from: "2026-12-01T00:00",
      to: "2027-01-01T00:00",
    });
  });

  it("日本時間の月末 23:59 は、まだその月", () => {
    // UTC 2026-12-31T14:59Z = 日本時間 2026-12-31 23:59
    expect(currentMonthRangeTokyo(new Date("2026-12-31T14:59:00Z"))).toEqual({
      from: "2026-12-01T00:00",
      to: "2027-01-01T00:00",
    });
  });

  it("日本時間で年が替わると、翌年 1 月を返す", () => {
    // UTC 2026-12-31T15:00Z = 日本時間 2027-01-01 00:00
    expect(currentMonthRangeTokyo(new Date("2026-12-31T15:00:00Z"))).toEqual({
      from: "2027-01-01T00:00",
      to: "2027-02-01T00:00",
    });
  });

  it("月の途中では、その月の 1 日から翌月 1 日まで", () => {
    expect(currentMonthRangeTokyo(new Date("2026-06-15T03:00:00Z"))).toEqual({
      from: "2026-06-01T00:00",
      to: "2026-07-01T00:00",
    });
  });
});

describe("minutesToHours", () => {
  it("分を時間に直し、小数 1 桁で返す", () => {
    expect(minutesToHours(90)).toBe("1.5");
    expect(minutesToHours(300)).toBe("5.0");
    expect(minutesToHours(0)).toBe("0.0");
    expect(minutesToHours(44_640)).toBe("744.0");
  });
});
