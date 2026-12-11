/**
 * AvailabilityCalendar（リソース詳細の空き状況カレンダー）の描画のコンポーネントテスト
 *
 * 表示モードと基準日は props で与える。「今」は 2026-12-11（金）10:30 に固定する。
 * 週表示: 予約済み、空き枠、過去、無効なリソースの枠と、ツールバーのリンク。
 * 月表示: 件数の表示と、日付セルのリンク先（その日の週表示）。
 */
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { AvailabilityCalendar } from "@/app/(authenticated)/resources/[id]/AvailabilityCalendar";
import type { CalendarView } from "@/lib/calendar";

const RESOURCE_ID = "550e8400-e29b-41d4-a716-446655440020";
const NOW = new Date(2026, 11, 11, 10, 30);

const SLOTS = [
  {
    reservationId: "550e8400-e29b-41d4-a716-446655440030",
    startAt: "2026-12-14T10:00:00",
    endAt: "2026-12-14T12:00:00",
  },
  {
    reservationId: "550e8400-e29b-41d4-a716-446655440031",
    startAt: "2026-12-14T15:00:00",
    endAt: "2026-12-14T16:00:00",
  },
];

function renderCalendar(
  options: { view?: CalendarView; date?: Date; isActive?: boolean; slots?: typeof SLOTS } = {},
) {
  return render(
    <AvailabilityCalendar
      resourceId={RESOURCE_ID}
      isActive={options.isActive ?? true}
      view={options.view ?? "week"}
      date={options.date ?? new Date(2026, 11, 14)}
      slots={options.slots ?? SLOTS}
      now={NOW}
    />,
  );
}

function hrefOf(testId: string): URL {
  const href = screen.getByTestId(testId).getAttribute("href");
  expect(href).not.toBeNull();
  return new URL(href as string, "http://localhost");
}

describe("週表示の枠", () => {
  it("予約済みの枠は「予約済み」と表示され、リンクにならない", () => {
    renderCalendar();

    for (const hour of ["10", "11", "15"]) {
      const cell = screen.getByTestId(`availability-calendar-slot-2026-12-14T${hour}`);
      expect(cell).toHaveTextContent("予約済み");
      expect(cell).toHaveAttribute("data-state", "occupied");
      expect(cell).toHaveAttribute("aria-disabled", "true");
      expect(cell).not.toHaveAttribute("href");
    }
  });

  it("予約の終了と同時に始まる枠（12:00）は空き枠になる", () => {
    renderCalendar();

    const cell = screen.getByTestId("availability-calendar-slot-2026-12-14T12");
    expect(cell).toHaveAttribute("data-state", "available");
  });

  it("空き枠は、開始と終了（1 時間後）を持つ予約申請フォームへのリンクになる", () => {
    renderCalendar();

    const url = hrefOf("availability-calendar-slot-2026-12-14T09");
    expect(url.pathname).toBe("/reservations/new");
    expect(url.searchParams.get("resourceId")).toBe(RESOURCE_ID);
    expect(url.searchParams.get("startAt")).toBe("2026-12-14T09:00");
    expect(url.searchParams.get("endAt")).toBe("2026-12-14T10:00");
  });

  it("開始が現在時刻より前の枠は、予約がなくてもリンクにならない", () => {
    renderCalendar({ date: new Date(2026, 11, 11) });

    // 現在は 10:30。10:00 の枠は開始が過去、11:00 の枠は未来
    const past = screen.getByTestId("availability-calendar-slot-2026-12-11T10");
    expect(past).toHaveAttribute("data-state", "unavailable");
    expect(past).not.toHaveAttribute("href");
    expect(screen.getByTestId("availability-calendar-slot-2026-12-11T11")).toHaveAttribute(
      "data-state",
      "available",
    );
  });

  it("無効なリソースでは、どの枠も予約申請へのリンクにならない", () => {
    const { container } = renderCalendar({ isActive: false });

    expect(screen.getByTestId("availability-calendar-slot-2026-12-14T09")).toHaveAttribute(
      "data-state",
      "unavailable",
    );
    expect(container.querySelector('a[href^="/reservations/new"]')).toBeNull();
    // 予約済みの表示は無効なリソースでも残る
    expect(screen.getByTestId("availability-calendar-slot-2026-12-14T10")).toHaveTextContent(
      "予約済み",
    );
  });

  it("日曜日から土曜日までの 7 日分を表示する", () => {
    renderCalendar();

    expect(screen.getByTestId("availability-calendar-heading")).toHaveTextContent(
      "2026-12-13 〜 2026-12-19",
    );
    expect(screen.getByText("12/13（日）")).toBeInTheDocument();
    expect(screen.getByText("12/19（土）")).toBeInTheDocument();
  });
});

describe("ツールバーのリンク", () => {
  it("週表示: 前へ・次へ・今日・週・月の移動先", () => {
    renderCalendar();

    expect(hrefOf("availability-calendar-prev-button").search).toBe("?view=week&date=2026-12-07");
    expect(hrefOf("availability-calendar-next-button").search).toBe("?view=week&date=2026-12-21");
    expect(hrefOf("availability-calendar-today-button").search).toBe("?view=week&date=2026-12-11");
    expect(hrefOf("availability-calendar-view-month-button").search).toBe(
      "?view=month&date=2026-12-14",
    );
    expect(hrefOf("availability-calendar-view-week-button").search).toBe(
      "?view=week&date=2026-12-14",
    );
    expect(hrefOf("availability-calendar-prev-button").pathname).toBe(`/resources/${RESOURCE_ID}`);
  });

  it("現在の表示モードのボタンに aria-current が付く", () => {
    renderCalendar();

    expect(screen.getByTestId("availability-calendar-view-week-button")).toHaveAttribute(
      "aria-current",
      "true",
    );
    expect(screen.getByTestId("availability-calendar-view-month-button")).not.toHaveAttribute(
      "aria-current",
    );
  });

  it("月表示: 前へ・次へは 1 か月ずつ動く（年をまたぐ）", () => {
    renderCalendar({ view: "month", date: new Date(2026, 11, 14) });

    expect(screen.getByTestId("availability-calendar-heading")).toHaveTextContent("2026年12月");
    expect(hrefOf("availability-calendar-prev-button").search).toBe("?view=month&date=2026-11-14");
    expect(hrefOf("availability-calendar-next-button").search).toBe("?view=month&date=2027-01-14");
  });
});

describe("月表示", () => {
  it("予約がある日に件数を表示し、ない日には表示しない", () => {
    renderCalendar({ view: "month" });

    const busyDay = screen.getByTestId("availability-calendar-day-2026-12-14");
    expect(busyDay).toHaveTextContent("2 件");
    expect(busyDay).toHaveAccessibleName(/予約済み 2 件/);
    expect(screen.getByTestId("availability-calendar-day-2026-12-15")).not.toHaveTextContent("件");
  });

  it("日付セルは、その日を基準日とした週表示へのリンクになる", () => {
    renderCalendar({ view: "month" });

    const url = hrefOf("availability-calendar-day-2026-12-15");
    expect(url.pathname).toBe(`/resources/${RESOURCE_ID}`);
    expect(url.search).toBe("?view=week&date=2026-12-15");
  });

  it("当月以外の日付（前後の週）もグリッドに含まれる", () => {
    renderCalendar({ view: "month" });

    // 2026-12 のグリッドは 11/29（日）から 2027-01-02（土）まで
    expect(screen.getByTestId("availability-calendar-day-2026-11-29")).toBeInTheDocument();
    expect(screen.getByTestId("availability-calendar-day-2027-01-02")).toBeInTheDocument();
    expect(screen.queryByTestId("availability-calendar-day-2027-01-03")).toBeNull();
  });
});
