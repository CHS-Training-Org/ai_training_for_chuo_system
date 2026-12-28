/**
 * ResourceFilterForm の送信処理のテスト（screen-spec.md §リソース一覧 キーワード入力欄）
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

/** 入力欄に値を入れて「絞り込む」を押し、遷移先の URL を返す。 */
function submit(keyword: string): URL {
  fireEvent.change(screen.getByLabelText("キーワード"), { target: { value: keyword } });
  fireEvent.click(screen.getByRole("button", { name: "絞り込む" }));
  return new URL(push.mock.lastCall?.[0] as string, "http://localhost");
}

describe("ResourceFilterForm", () => {
  beforeEach(() => {
    cleanup();
    push.mockClear();
  });

  it("前後の空白を除いたキーワードを keyword に付ける", () => {
    render(<ResourceFilterForm />);

    expect(submit("  会議 室\u3000").searchParams.get("keyword")).toBe("会議 室");
  });

  it.each(["", "   ", "\u3000"])("キーワードが %j のときは keyword を付けない", (value) => {
    render(<ResourceFilterForm defaultKeyword="会議" />);

    expect(submit(value).searchParams.has("keyword")).toBe(false);
  });

  it("カテゴリの条件と併せて付ける", () => {
    render(<ResourceFilterForm defaultCategory="ROOM" />);

    const url = submit("会議");

    expect(url.searchParams.get("category")).toBe("ROOM");
    expect(url.searchParams.get("keyword")).toBe("会議");
  });

  it("入力欄の初期値は defaultKeyword、上限は 100 文字", () => {
    render(<ResourceFilterForm defaultKeyword="会議" />);

    const input = screen.getByLabelText("キーワード");

    expect(input).toHaveValue("会議");
    expect(input).toHaveAttribute("maxlength", "100");
  });
});
