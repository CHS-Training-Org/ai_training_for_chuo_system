/**
 * 利用実績画面の純関数のテスト
 * screen-spec.md §統計 /admin/statistics（当月の初期値は Asia/Tokyo 基準）準拠。
 */
import { describe, it, expect } from "vitest";
import {
  buildChartRows,
  currentMonthRangeTokyo,
  minutesToHours,
  resolvePeriod,
} from "@/lib/statistics";
import type { ResourceUsageResponse } from "@/lib/types/api";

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

describe("resolvePeriod", () => {
  const now = new Date("2026-12-15T03:00:00Z");

  it("from と to が両方あれば URL の値をそのまま使う", () => {
    expect(resolvePeriod({ from: "2026-01-01T00:00", to: "2026-02-01T00:00" }, now)).toEqual({
      from: "2026-01-01T00:00",
      to: "2026-02-01T00:00",
    });
  });

  it("from だけなら当月にする", () => {
    expect(resolvePeriod({ from: "2026-01-01T00:00" }, now)).toEqual({
      from: "2026-12-01T00:00",
      to: "2027-01-01T00:00",
    });
  });

  it("to だけなら当月にする", () => {
    expect(resolvePeriod({ to: "2026-02-01T00:00" }, now)).toEqual({
      from: "2026-12-01T00:00",
      to: "2027-01-01T00:00",
    });
  });

  it("両方なければ当月にする", () => {
    expect(resolvePeriod({}, now)).toEqual({
      from: "2026-12-01T00:00",
      to: "2027-01-01T00:00",
    });
  });
});

describe("buildChartRows", () => {
  const data = [
    { resourceName: "会議室A", reservationCount: 3, totalMinutes: 90 },
    { resourceName: "プロジェクターB", reservationCount: 1, totalMinutes: 30 },
  ] as ResourceUsageResponse[];

  it("件数の行は reservationCount、時間の行は分を時間に直した値で、名前と順序を保つ", () => {
    expect(buildChartRows(data)).toEqual({
      countRows: [
        { name: "会議室A", value: 3 },
        { name: "プロジェクターB", value: 1 },
      ],
      hourRows: [
        { name: "会議室A", value: 1.5 },
        { name: "プロジェクターB", value: 0.5 },
      ],
    });
  });

  it("空配列なら空の行を返す", () => {
    expect(buildChartRows([])).toEqual({ countRows: [], hourRows: [] });
  });
});
