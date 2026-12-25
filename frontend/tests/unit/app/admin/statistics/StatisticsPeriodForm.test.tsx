/**
 * StatisticsPeriodForm のコンポーネントテスト
 * screen-spec.md §統計 /admin/statistics のバリデーション（期間の前後）準拠。
 *
 * next/navigation の useRouter をモックし、「集計する」送信時に router.push へ渡る URL を検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const { push } = vi.hoisted(() => ({ push: vi.fn() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
}));

import { StatisticsPeriodForm } from "@/app/(authenticated)/admin/statistics/StatisticsPeriodForm";

/**
 * 期間を入力して「集計する」を押す。
 *
 * jsdom の datetime-local 入力欄はキー入力での値の組み立てに対応しないため、値は change イベントで直接入れる。
 */
async function setPeriodAndSubmit(from: string, to: string) {
  const user = userEvent.setup();
  fireEvent.change(screen.getByTestId("statistics-period-from-input"), {
    target: { value: from },
  });
  fireEvent.change(screen.getByTestId("statistics-period-to-input"), { target: { value: to } });
  await user.click(screen.getByTestId("statistics-period-submit-button"));
}

describe("StatisticsPeriodForm", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("初期値が入力欄に入っている", () => {
    render(<StatisticsPeriodForm defaultFrom="2026-12-01T00:00" defaultTo="2027-01-01T00:00" />);

    expect(screen.getByTestId("statistics-period-from-input")).toHaveValue("2026-12-01T00:00");
    expect(screen.getByTestId("statistics-period-to-input")).toHaveValue("2027-01-01T00:00");
  });

  it("正しい期間なら ?from=&to= を付けて /admin/statistics に遷移する（US-02 の 1）", async () => {
    render(<StatisticsPeriodForm defaultFrom="2026-12-01T00:00" defaultTo="2027-01-01T00:00" />);

    await setPeriodAndSubmit("2026-11-01T00:00", "2026-12-01T00:00");

    expect(push).toHaveBeenCalledTimes(1);
    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.pathname).toBe("/admin/statistics");
    expect(url.searchParams.get("from")).toBe("2026-11-01T00:00");
    expect(url.searchParams.get("to")).toBe("2026-12-01T00:00");
    expect(screen.queryByTestId("statistics-period-error")).not.toBeInTheDocument();
  });

  it("開始が終了より後なら、メッセージを表示して遷移しない（US-02 の 2）", async () => {
    render(<StatisticsPeriodForm defaultFrom="2026-12-01T00:00" defaultTo="2027-01-01T00:00" />);

    await setPeriodAndSubmit("2026-12-10T00:00", "2026-12-01T00:00");

    expect(push).not.toHaveBeenCalled();
    expect(screen.getByTestId("statistics-period-error")).toHaveTextContent(
      "開始日時は終了日時より前にしてください。",
    );
  });

  it("開始と終了が同じなら、メッセージを表示して遷移しない（US-02 の 2）", async () => {
    render(<StatisticsPeriodForm defaultFrom="2026-12-01T00:00" defaultTo="2027-01-01T00:00" />);

    await setPeriodAndSubmit("2026-12-01T00:00", "2026-12-01T00:00");

    expect(push).not.toHaveBeenCalled();
    expect(screen.getByTestId("statistics-period-error")).toHaveTextContent(
      "開始日時は終了日時より前にしてください。",
    );
  });

  it("どちらかが空なら、メッセージを表示して遷移しない", async () => {
    render(<StatisticsPeriodForm defaultFrom="2026-12-01T00:00" defaultTo="2027-01-01T00:00" />);

    await setPeriodAndSubmit("2026-12-01T00:00", "");

    expect(push).not.toHaveBeenCalled();
    expect(screen.getByTestId("statistics-period-error")).toHaveTextContent(
      "開始日時と終了日時を入力してください。",
    );
  });
});
