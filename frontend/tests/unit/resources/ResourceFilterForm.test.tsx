/**
 * ResourceFilterForm のユニットテスト（キーワード欄）
 *
 * next/navigation をモックし、送信・リセットで router.push に渡す URL を検証する。
 * カテゴリの Select（Radix）は操作せず、キーワードと日時の入力だけを扱う。
 */
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const { push } = vi.hoisted(() => ({ push: vi.fn() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";

const KEYWORD_TEST_ID = "resource-filter-keyword-input";

describe("ResourceFilterForm（キーワード欄）", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("defaultKeyword を入力欄の初期値として表示する", () => {
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    expect(screen.getByTestId(KEYWORD_TEST_ID)).toHaveValue("会議室");
  });

  it("defaultKeyword がなければ入力欄は空", () => {
    render(<ResourceFilterForm />);

    expect(screen.getByTestId(KEYWORD_TEST_ID)).toHaveValue("");
  });

  it("送信すると keyword を URL パラメータに付ける（前後の空白は除く）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId(KEYWORD_TEST_ID), "  会議室  ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    expect(push).toHaveBeenCalledWith(`/resources?keyword=${encodeURIComponent("会議室")}`);
  });

  it("キーワードが空のまま送信すると keyword を付けない（条件の解除）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.clear(screen.getByTestId(KEYWORD_TEST_ID));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    expect(push.mock.calls[0][0]).not.toContain("keyword");
  });

  it("空白だけのキーワードは keyword を付けない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId(KEYWORD_TEST_ID), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push.mock.calls[0][0]).not.toContain("keyword");
  });

  it("keyword と開始・終了日時を同時に付けられる", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId(KEYWORD_TEST_ID), "プロジェクター");
    fireEvent.change(screen.getByLabelText("開始日時"), { target: { value: "2026-06-10T09:00" } });
    fireEvent.change(screen.getByLabelText("終了日時"), { target: { value: "2026-06-10T12:00" } });
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.pathname).toBe("/resources");
    expect(url.searchParams.get("keyword")).toBe("プロジェクター");
    expect(url.searchParams.get("from")).toBe("2026-06-10T09:00");
    expect(url.searchParams.get("to")).toBe("2026-06-10T12:00");
  });

  it("リセットすると keyword を含まない /resources に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.click(screen.getByRole("button", { name: "リセット" }));

    expect(push).toHaveBeenCalledWith("/resources");
  });
});
