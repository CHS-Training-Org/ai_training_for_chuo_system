/**
 * カレンダービューの日付計算（src/lib/calendar.ts）のユニットテスト
 *
 * 2026-12-11 は金曜日。日付は壁時計（ローカル日時）で組み立てるため、テストでも
 * `new Date(年, 月, 日, 時, 分)` を使い、実行環境のタイムゾーンに依存しない。
 */
import { describe, expect, it } from "vitest";
import {
  addMonths,
  buildReservationHref,
  countSlotsOnDay,
  formatApiDateTime,
  formatDate,
  formatLocalDateTime,
  getMonthGrid,
  getVisibleRange,
  getWeekDays,
  isSlotOccupied,
  isSlotSelectable,
  nowInTokyo,
  parseCalendarParams,
  parseDate,
  parseDateTimeLocal,
  shiftDate,
  startOfWeek,
} from "@/lib/calendar";

/** 月は 1 始まりで書く（new Date の 0 始まりと取り違えないため） */
function at(year: number, month: number, day: number, hour = 0, minute = 0): Date {
  return new Date(year, month - 1, day, hour, minute);
}

function slot(start: string, end: string) {
  return { startAt: start, endAt: end };
}

describe("startOfWeek / getWeekDays（日曜日始まり）", () => {
  it("金曜日の週は、直前の日曜日から始まる", () => {
    expect(formatDate(startOfWeek(at(2026, 12, 11, 15, 30)))).toBe("2026-12-06");
  });

  it("日曜日はその日が週の開始", () => {
    expect(formatDate(startOfWeek(at(2026, 12, 6)))).toBe("2026-12-06");
  });

  it("土曜日は同じ週の最終日", () => {
    expect(formatDate(startOfWeek(at(2026, 12, 12)))).toBe("2026-12-06");
  });

  it("月をまたぐ週: 日曜日から土曜日までの 7 日を返す", () => {
    const days = getWeekDays(at(2026, 12, 31));
    expect(days.map(formatDate)).toEqual([
      "2026-12-27",
      "2026-12-28",
      "2026-12-29",
      "2026-12-30",
      "2026-12-31",
      "2027-01-01",
      "2027-01-02",
    ]);
  });
});

describe("getMonthGrid（日曜日始まりの月グリッド）", () => {
  it("2026-12: 1 日が火曜日なので、11/29 から始まり 5 週になる", () => {
    const grid = getMonthGrid(at(2026, 12, 15));
    expect(grid).toHaveLength(5);
    expect(formatDate(grid[0][0])).toBe("2026-11-29");
    expect(formatDate(grid[4][6])).toBe("2027-01-02");
  });

  it("2026-02: 1 日が日曜日で末日が土曜日なので、ちょうど 4 週になる", () => {
    const grid = getMonthGrid(at(2026, 2, 10));
    expect(grid).toHaveLength(4);
    expect(formatDate(grid[0][0])).toBe("2026-02-01");
    expect(formatDate(grid[3][6])).toBe("2026-02-28");
  });

  it("2026-08: 1 日が土曜日なので、7/26 から始まり 6 週になる", () => {
    const grid = getMonthGrid(at(2026, 8, 20));
    expect(grid).toHaveLength(6);
    expect(formatDate(grid[0][0])).toBe("2026-07-26");
    expect(formatDate(grid[5][6])).toBe("2026-09-05");
  });

  it("各週は 7 日で、連続している", () => {
    const days = getMonthGrid(at(2026, 12, 15)).flat();
    expect(days).toHaveLength(35);
    for (let i = 1; i < days.length; i++) {
      expect(days[i].getTime() - days[i - 1].getTime()).toBe(24 * 60 * 60 * 1000);
    }
  });
});

describe("getVisibleRange", () => {
  it("週表示: 日曜 0:00 から翌週の日曜 0:00（含まない）まで", () => {
    const { from, to } = getVisibleRange("week", at(2026, 12, 11));
    expect(formatApiDateTime(from)).toBe("2026-12-06T00:00:00");
    expect(formatApiDateTime(to)).toBe("2026-12-13T00:00:00");
  });

  it("月表示: グリッド全体（前後の週を含む）", () => {
    const { from, to } = getVisibleRange("month", at(2026, 12, 11));
    expect(formatApiDateTime(from)).toBe("2026-11-29T00:00:00");
    expect(formatApiDateTime(to)).toBe("2027-01-03T00:00:00");
  });
});

describe("shiftDate / addMonths", () => {
  it("週表示: 前へ・次へで 1 週間動く（年をまたぐ）", () => {
    expect(formatDate(shiftDate("week", at(2026, 12, 28), 1))).toBe("2027-01-04");
    expect(formatDate(shiftDate("week", at(2027, 1, 3), -1))).toBe("2026-12-27");
  });

  it("月表示: 前へ・次へで 1 か月動く（年をまたぐ）", () => {
    expect(formatDate(shiftDate("month", at(2026, 12, 15), 1))).toBe("2027-01-15");
    expect(formatDate(shiftDate("month", at(2027, 1, 15), -1))).toBe("2026-12-15");
  });

  it("移動先に同じ日がなければ、その月の末日に切り詰める", () => {
    expect(formatDate(addMonths(at(2027, 1, 31), 1))).toBe("2027-02-28");
    expect(formatDate(addMonths(at(2028, 1, 31), 1))).toBe("2028-02-29");
    expect(formatDate(addMonths(at(2026, 3, 31), -1))).toBe("2026-02-28");
  });
});

describe("parseDate / parseDateTimeLocal / parseCalendarParams", () => {
  it("parseDate: 妥当な日付だけを解釈する", () => {
    expect(formatDate(parseDate("2026-12-14")!)).toBe("2026-12-14");
    expect(parseDate("2026-02-30")).toBeUndefined();
    expect(parseDate("2026-1-5")).toBeUndefined();
    expect(parseDate("abc")).toBeUndefined();
    expect(parseDate(undefined)).toBeUndefined();
  });

  it("parseDateTimeLocal: YYYY-MM-DDTHH:mm の妥当な値だけを返す", () => {
    expect(parseDateTimeLocal("2026-12-14T10:00")).toBe("2026-12-14T10:00");
    expect(parseDateTimeLocal("2026-12-15T00:00")).toBe("2026-12-15T00:00");
    expect(parseDateTimeLocal("2026-12-14 10:00")).toBeUndefined();
    expect(parseDateTimeLocal("2026-12-14T10:00:00")).toBeUndefined();
    expect(parseDateTimeLocal("2026-12-14T25:00")).toBeUndefined();
    expect(parseDateTimeLocal("2026-13-01T10:00")).toBeUndefined();
    expect(parseDateTimeLocal("2026-02-30T10:00")).toBeUndefined();
    expect(parseDateTimeLocal("")).toBeUndefined();
    expect(parseDateTimeLocal(undefined)).toBeUndefined();
  });

  it("parseCalendarParams: 未指定なら、今日を含む週の週表示", () => {
    const { view, date } = parseCalendarParams({}, at(2026, 12, 11, 15, 30));
    expect(view).toBe("week");
    expect(formatLocalDateTime(date)).toBe("2026-12-11T00:00");
  });

  it("parseCalendarParams: 月表示と基準日を解釈する", () => {
    const { view, date } = parseCalendarParams(
      { view: "month", date: "2026-12-14" },
      at(2026, 12, 11),
    );
    expect(view).toBe("month");
    expect(formatDate(date)).toBe("2026-12-14");
  });

  it("parseCalendarParams: 不正な値は既定値（週表示・今日）に戻す", () => {
    const { view, date } = parseCalendarParams(
      { view: "year", date: "2026-02-30" },
      at(2026, 12, 11),
    );
    expect(view).toBe("week");
    expect(formatDate(date)).toBe("2026-12-11");
  });
});

describe("nowInTokyo", () => {
  it("UTC の時刻から、日本時間の壁時計を返す", () => {
    expect(formatLocalDateTime(nowInTokyo(new Date("2026-12-11T03:30:00Z")))).toBe(
      "2026-12-11T12:30",
    );
  });

  it("日付をまたぐ: UTC の 12/11 15:30 は、日本時間では 12/12 0:30", () => {
    expect(formatLocalDateTime(nowInTokyo(new Date("2026-12-11T15:30:00Z")))).toBe(
      "2026-12-12T00:30",
    );
  });

  it("日本時間の 23:59 は翌日にならない", () => {
    expect(formatLocalDateTime(nowInTokyo(new Date("2026-12-11T14:59:59Z")))).toBe(
      "2026-12-11T23:59",
    );
  });
});

describe("isSlotOccupied（半開区間 [開始, 終了)）", () => {
  const slotStart = at(2026, 12, 14, 10);

  it("枠をまたぐ予約は占有する", () => {
    expect(isSlotOccupied(slotStart, [slot("2026-12-14T09:30:00", "2026-12-14T10:30:00")])).toBe(
      true,
    );
  });

  it("枠の内側に収まる予約は占有する", () => {
    expect(isSlotOccupied(slotStart, [slot("2026-12-14T10:15:00", "2026-12-14T10:45:00")])).toBe(
      true,
    );
  });

  it("枠を覆う長い予約は占有する", () => {
    expect(isSlotOccupied(slotStart, [slot("2026-12-14T09:00:00", "2026-12-14T12:00:00")])).toBe(
      true,
    );
  });

  it("枠の開始と同時に終わる予約（隣接）は占有しない", () => {
    expect(isSlotOccupied(slotStart, [slot("2026-12-14T09:00:00", "2026-12-14T10:00:00")])).toBe(
      false,
    );
  });

  it("枠の終了と同時に始まる予約（隣接）は占有しない", () => {
    expect(isSlotOccupied(slotStart, [slot("2026-12-14T11:00:00", "2026-12-14T12:00:00")])).toBe(
      false,
    );
  });

  it("予約がなければ占有しない", () => {
    expect(isSlotOccupied(slotStart, [])).toBe(false);
  });
});

describe("countSlotsOnDay", () => {
  const slots = [
    slot("2026-12-14T10:00:00", "2026-12-14T11:00:00"),
    slot("2026-12-14T15:00:00", "2026-12-14T16:00:00"),
    slot("2026-12-14T23:00:00", "2026-12-15T01:00:00"),
  ];

  it("その日に重なる予約の件数を返す", () => {
    expect(countSlotsOnDay(at(2026, 12, 14), slots)).toBe(3);
  });

  it("日付をまたぐ予約は、両方の日で数える", () => {
    expect(countSlotsOnDay(at(2026, 12, 15), slots)).toBe(1);
  });

  it("翌日 0:00 に始まる予約は前日に含めない", () => {
    expect(
      countSlotsOnDay(at(2026, 12, 14), [slot("2026-12-15T00:00:00", "2026-12-15T01:00:00")]),
    ).toBe(0);
  });
});

describe("isSlotSelectable", () => {
  const now = at(2026, 12, 11, 10, 30);
  const base = { now, isActive: true, slots: [] as ReturnType<typeof slot>[] };

  it("未来の空き枠は選べる", () => {
    expect(isSlotSelectable({ ...base, slotStart: at(2026, 12, 11, 11) })).toBe(true);
  });

  it("開始が現在時刻と同じ枠は選べる", () => {
    expect(
      isSlotSelectable({ ...base, now: at(2026, 12, 11, 11), slotStart: at(2026, 12, 11, 11) }),
    ).toBe(true);
  });

  it("開始が現在時刻より前の枠（今の時間帯を含む）は選べない", () => {
    expect(isSlotSelectable({ ...base, slotStart: at(2026, 12, 11, 10) })).toBe(false);
    expect(isSlotSelectable({ ...base, slotStart: at(2026, 12, 10, 15) })).toBe(false);
  });

  it("無効なリソースの枠は選べない", () => {
    expect(isSlotSelectable({ ...base, isActive: false, slotStart: at(2026, 12, 14, 10) })).toBe(
      false,
    );
  });

  it("予約済みの枠は選べない", () => {
    expect(
      isSlotSelectable({
        ...base,
        slotStart: at(2026, 12, 14, 10),
        slots: [slot("2026-12-14T10:00:00", "2026-12-14T11:00:00")],
      }),
    ).toBe(false);
  });
});

describe("buildReservationHref", () => {
  it("リソース ID と、開始・終了（開始の 1 時間後）をクエリに入れる", () => {
    const href = buildReservationHref("res-1", at(2026, 12, 14, 10));
    const url = new URL(href, "http://localhost");
    expect(url.pathname).toBe("/reservations/new");
    expect(url.searchParams.get("resourceId")).toBe("res-1");
    expect(url.searchParams.get("startAt")).toBe("2026-12-14T10:00");
    expect(url.searchParams.get("endAt")).toBe("2026-12-14T11:00");
  });

  it("23 時の枠は、終了が翌日 0:00 になる", () => {
    const url = new URL(buildReservationHref("res-1", at(2026, 12, 14, 23)), "http://localhost");
    expect(url.searchParams.get("startAt")).toBe("2026-12-14T23:00");
    expect(url.searchParams.get("endAt")).toBe("2026-12-15T00:00");
  });
});
