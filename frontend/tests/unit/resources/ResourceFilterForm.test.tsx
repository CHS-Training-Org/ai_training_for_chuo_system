/**
 * ResourceFilterForm のユニットテスト（キーワード入力欄）。
 * next/navigation をモックし、「絞り込む」送信時に push される URL を検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

describe("ResourceFilterForm: キーワード入力欄", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("キーワード入力欄があり、最大 100 文字に制限されている", () => {
    render(<ResourceFilterForm />);

    const input = screen.getByTestId("resource-filter-form-keyword-input");
    expect(input).toHaveAttribute("maxlength", "100");
  });

  it("defaultKeyword が入力欄の初期値になる", () => {
    render(<ResourceFilterForm defaultKeyword="会議" />);

    expect(screen.getByTestId("resource-filter-form-keyword-input")).toHaveValue("会議");
  });

  it("キーワードを入力して送信すると、keyword を URL に付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-form-keyword-input"), "プロジェクター");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    const url = new URL(push.mock.calls[0][0], "http://localhost");
    expect(url.pathname).toBe("/resources");
    expect(url.searchParams.get("keyword")).toBe("プロジェクター");
  });

  it("キーワードの前後の空白は除去して URL に付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-form-keyword-input"), "  会議  ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0], "http://localhost");
    expect(url.searchParams.get("keyword")).toBe("会議");
  });

  it("キーワードを空にして送信すると、keyword を URL に付けない（条件が解除される）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    await user.clear(screen.getByTestId("resource-filter-form-keyword-input"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0], "http://localhost");
    expect(url.searchParams.has("keyword")).toBe(false);
  });

  it("空白だけのキーワードは、keyword を URL に付けない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-form-keyword-input"), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0], "http://localhost");
    expect(url.searchParams.has("keyword")).toBe(false);
  });

  it("送信すると page を付けない（1 ページ目に戻る）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0], "http://localhost");
    expect(url.searchParams.get("keyword")).toBe("会議");
    expect(url.searchParams.has("page")).toBe(false);
  });
});
