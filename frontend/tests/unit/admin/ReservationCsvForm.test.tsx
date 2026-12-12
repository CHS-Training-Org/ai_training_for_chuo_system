/// <reference types="vitest/globals" />
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect } from "vitest";
import { ReservationCsvForm } from "@/app/(authenticated)/admin/reservations/ReservationCsvForm";

/** ダウンロードリンクの href を返す。 */
function downloadHref(): string | null {
  return screen.getByRole("link", { name: "CSV ダウンロード" }).getAttribute("href");
}

describe("ReservationCsvForm", () => {
  it("初期状態では、条件なしのダウンロードリンクが表示される", () => {
    render(<ReservationCsvForm />);

    const link = screen.getByRole("link", { name: "CSV ダウンロード" });
    expect(link).toHaveAttribute("href", "/api/admin/reports/reservations");
    expect(link).toHaveAttribute("download");
  });

  it("ステータスのチェックボックスが、日本語ラベルで 5 つ表示される", () => {
    render(<ReservationCsvForm />);

    for (const label of ["ドラフト", "承認待ち", "承認済み", "却下", "キャンセル済み"]) {
      expect(screen.getByRole("checkbox", { name: label })).not.toBeChecked();
    }
  });

  it("期間を入力すると、リンクの href に from / to が付く", async () => {
    const user = userEvent.setup();
    render(<ReservationCsvForm />);

    await user.type(screen.getByLabelText("開始日（から）"), "2026-12-01");
    await user.type(screen.getByLabelText("開始日（まで）"), "2026-12-31");

    expect(downloadHref()).toBe("/api/admin/reports/reservations?from=2026-12-01&to=2026-12-31");
  });

  it("ステータスを選ぶと、enum の値で status が付き、外すと消える", async () => {
    const user = userEvent.setup();
    render(<ReservationCsvForm />);

    await user.click(screen.getByRole("checkbox", { name: "承認待ち" }));
    await user.click(screen.getByRole("checkbox", { name: "却下" }));
    expect(downloadHref()).toBe("/api/admin/reports/reservations?status=PENDING&status=REJECTED");

    await user.click(screen.getByRole("checkbox", { name: "承認待ち" }));
    expect(downloadHref()).toBe("/api/admin/reports/reservations?status=REJECTED");
  });

  it("開始日が終了日より後のときは、エラーを表示してダウンロードできなくする", async () => {
    const user = userEvent.setup();
    render(<ReservationCsvForm />);

    await user.type(screen.getByLabelText("開始日（から）"), "2026-12-31");
    await user.type(screen.getByLabelText("開始日（まで）"), "2026-12-01");

    expect(screen.getByRole("alert")).toHaveTextContent(
      "開始日は終了日以前の日付を指定してください。",
    );
    expect(screen.queryByRole("link", { name: "CSV ダウンロード" })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "CSV ダウンロード" })).toBeDisabled();
  });

  it("期間を直すと、エラーが消えてダウンロードできる", async () => {
    const user = userEvent.setup();
    render(<ReservationCsvForm />);
    await user.type(screen.getByLabelText("開始日（から）"), "2026-12-31");
    await user.type(screen.getByLabelText("開始日（まで）"), "2026-12-01");

    await user.clear(screen.getByLabelText("開始日（から）"));
    await user.type(screen.getByLabelText("開始日（から）"), "2026-12-01");

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "CSV ダウンロード" })).toBeInTheDocument();
  });
});
