/**
 * UsageTable / UsageCharts のコンポーネントテスト
 * screen-spec.md §統計 /admin/statistics の一覧表・グラフ準拠。
 *
 * jsdom では recharts の ResponsiveContainer の幅が 0 になり棒が描かれないため、
 * UsageCharts は 2 つのグラフ枠と見出しが出て例外にならないことだけを確かめる。
 */
import { describe, it, expect, vi, beforeAll } from "vitest";
import { render, screen, within } from "@testing-library/react";
import { UsageTable } from "@/app/(authenticated)/admin/statistics/UsageTable";
import { UsageCharts } from "@/app/(authenticated)/admin/statistics/UsageCharts";
import type { ResourceUsageResponse } from "@/lib/types/api";

const USAGE: ResourceUsageResponse[] = [
  {
    resourceId: "550e8400-e29b-41d4-a716-446655440020",
    resourceName: "会議室A",
    category: "ROOM",
    isActive: true,
    reservationCount: 3,
    totalMinutes: 300,
  },
  {
    resourceId: "550e8400-e29b-41d4-a716-446655440022",
    resourceName: "会議室D",
    category: "ROOM",
    isActive: true,
    reservationCount: 2,
    totalMinutes: 90,
  },
  {
    resourceId: "550e8400-e29b-41d4-a716-446655440021",
    resourceName: "旧会議室",
    category: "ROOM",
    isActive: false,
    reservationCount: 0,
    totalMinutes: 0,
  },
];

const NO_RESERVATIONS: ResourceUsageResponse[] = USAGE.map((u) => ({
  ...u,
  reservationCount: 0,
  totalMinutes: 0,
}));

describe("UsageTable", () => {
  it("リソース名・件数・合計時間（小数 1 桁）・状態を API の順に表示する（US-03 の 7）", () => {
    render(<UsageTable data={USAGE} />);

    const rows = screen.getAllByTestId("statistics-usage-row");
    expect(rows).toHaveLength(3);

    const d = within(rows[1]);
    expect(d.getByText("会議室D")).toBeInTheDocument();
    expect(d.getByText("2")).toBeInTheDocument();
    expect(d.getByText("1.5")).toBeInTheDocument();
    expect(d.getByText("有効")).toBeInTheDocument();

    expect(within(rows[0]).getByText("会議室A")).toBeInTheDocument();
    expect(within(rows[0]).getByText("5.0")).toBeInTheDocument();
  });

  it("無効なリソースは状態が「無効」と表示され、0 件・0.0 時間になる（US-03 の 5）", () => {
    render(<UsageTable data={USAGE} />);

    const inactive = within(screen.getAllByTestId("statistics-usage-row")[2]);
    expect(inactive.getByText("旧会議室")).toBeInTheDocument();
    expect(inactive.getByText("0")).toBeInTheDocument();
    expect(inactive.getByText("0.0")).toBeInTheDocument();
    expect(inactive.getByText("無効")).toBeInTheDocument();
  });

  it("予約が 1 件でもあれば、予約なしのメッセージは出ない", () => {
    render(<UsageTable data={USAGE} />);
    expect(screen.queryByTestId("statistics-empty-message")).not.toBeInTheDocument();
  });

  it("全リソースが 0 件なら「承認済みの予約はありません」と表示する（US-01 の 3）", () => {
    render(<UsageTable data={NO_RESERVATIONS} />);

    expect(screen.getByTestId("statistics-empty-message")).toHaveTextContent(
      "承認済みの予約はありません",
    );
    // 0 件でもリソースの行は出る
    expect(screen.getAllByTestId("statistics-usage-row")).toHaveLength(3);
  });
});

describe("UsageCharts", () => {
  beforeAll(() => {
    // jsdom には ResizeObserver が無いため、recharts の ResponsiveContainer 用に置き換える
    vi.stubGlobal(
      "ResizeObserver",
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      },
    );
  });

  it("件数と合計時間の 2 つのグラフを見出し付きで表示する", () => {
    render(<UsageCharts data={USAGE} />);

    expect(
      within(screen.getByTestId("statistics-count-chart")).getByText("予約件数"),
    ).toBeInTheDocument();
    expect(
      within(screen.getByTestId("statistics-hours-chart")).getByText("合計時間（時間）"),
    ).toBeInTheDocument();
  });
});
