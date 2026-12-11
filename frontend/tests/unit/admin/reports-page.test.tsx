/**
 * /admin/reports（帳票出力画面）の描画テスト。screen-spec.md §帳票出力 準拠。
 */
import { describe, it, expect } from "vitest";
import { render, screen } from "@testing-library/react";
import AdminReportsPage from "@/app/(authenticated)/admin/reports/page";

describe("AdminReportsPage", () => {
  it("BFF を GET で呼ぶネイティブフォームである", () => {
    const { container } = render(<AdminReportsPage />);

    const form = container.querySelector("form");
    expect(form).not.toBeNull();
    expect(form?.getAttribute("method")?.toUpperCase()).toBe("GET");
    expect(form?.getAttribute("action")).toBe("/api/reports/reservations/csv");
  });

  it("期間の入力欄（from・to）は日付入力で、初期値は空", () => {
    render(<AdminReportsPage />);

    const from = screen.getByLabelText("開始日（から）") as HTMLInputElement;
    const to = screen.getByLabelText("開始日（まで）") as HTMLInputElement;
    expect(from.type).toBe("date");
    expect(from.name).toBe("from");
    expect(from.value).toBe("");
    expect(to.type).toBe("date");
    expect(to.name).toBe("to");
    expect(to.value).toBe("");
  });

  it("ステータスは 4 つのチェックボックスで、初期状態はすべてチェック済み", () => {
    render(<AdminReportsPage />);

    const boxes = screen.getAllByRole("checkbox") as HTMLInputElement[];
    expect(boxes.map((b) => b.value)).toEqual(["PENDING", "APPROVED", "REJECTED", "CANCELLED"]);
    expect(boxes.every((b) => b.name === "status")).toBe(true);
    expect(boxes.every((b) => b.checked)).toBe(true);
    expect(screen.getByLabelText("承認待ち")).toBeInTheDocument();
    expect(screen.getByLabelText("承認済み")).toBeInTheDocument();
    expect(screen.getByLabelText("却下")).toBeInTheDocument();
    expect(screen.getByLabelText("キャンセル済み")).toBeInTheDocument();
  });

  it("ドラフトは選択肢に出さない", () => {
    render(<AdminReportsPage />);

    expect(screen.queryByLabelText("ドラフト")).toBeNull();
    expect(screen.queryByDisplayValue("DRAFT")).toBeNull();
  });

  it("「CSV ダウンロード」ボタン（submit）と補足文がある", () => {
    render(<AdminReportsPage />);

    const button = screen.getByRole("button", { name: "CSV ダウンロード" });
    expect(button).toHaveAttribute("type", "submit");
    expect(
      screen.getByText(/ステータスを選ばない場合は、ドラフトを除くすべてが対象です/),
    ).toBeInTheDocument();
  });
});
