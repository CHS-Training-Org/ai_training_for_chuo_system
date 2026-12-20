/**
 * ResourceFilterForm のユニットテスト。
 * キーワード入力の trim（全角スペース含む）と、URL パラメータへの反映を確認する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm, normalizeKeyword } =
  await import("@/app/(authenticated)/resources/ResourceFilterForm");

beforeEach(() => {
  push.mockClear();
});

describe("normalizeKeyword", () => {
  it("前後の半角・全角スペースを除去し、内部の空白は残す", () => {
    expect(normalizeKeyword("  会議室 A  ")).toBe("会議室 A");
    expect(normalizeKeyword("　会議　")).toBe("会議");
  });

  it("空白のみは空文字になる", () => {
    expect(normalizeKeyword("   ")).toBe("");
    expect(normalizeKeyword("　")).toBe("");
  });
});

describe("ResourceFilterForm keyword", () => {
  it("defaultKeyword が入力欄の初期値になる", () => {
    render(<ResourceFilterForm defaultKeyword="会議" />);
    expect(screen.getByLabelText("キーワード")).toHaveValue("会議");
  });

  it("前後の空白を除去して keyword を URL に載せる", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "　 Room A 　");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.pathname).toBe("/resources");
    expect(url.searchParams.get("keyword")).toBe("Room A");
  });

  it("空白のみ・未入力のときは keyword を URL に載せない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="旧" />);

    const input = screen.getByLabelText("キーワード");
    await user.clear(input);
    await user.type(input, "　  ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.searchParams.has("keyword")).toBe(false);
  });
});
