/**
 * ResourceFilterForm（リソース一覧のフィルタフォーム）の送信処理のユニットテスト。
 * next/navigation をモックし、router.push に渡る URL を検証する。
 */
import { describe, it, expect, vi, beforeEach, beforeAll } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const push = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

// 全角スペース（U+3000）。ソースに直接書くと読みにくいため文字コードから作る。
const IDEOGRAPHIC_SPACE = String.fromCharCode(0x3000);

/** push に渡った URL（1 回目の呼び出し）のクエリを取り出す。 */
function pushedUrl(): URL {
  expect(push).toHaveBeenCalledTimes(1);
  const arg = push.mock.calls[0][0] as string;
  expect(arg.startsWith("/resources?")).toBe(true);
  return new URL(arg, "http://localhost");
}

beforeAll(() => {
  // Radix Select が jsdom に無い API を呼ぶため、テスト用に補う。
  Element.prototype.hasPointerCapture ??= () => false;
  Element.prototype.setPointerCapture ??= () => {};
  Element.prototype.releasePointerCapture ??= () => {};
  Element.prototype.scrollIntoView ??= () => {};
});

beforeEach(() => {
  push.mockClear();
});

describe("ResourceFilterForm: 送信処理", () => {
  it("keyword を入力して送信すると、URL に keyword が付く", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "会議室");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = pushedUrl();
    expect(url.searchParams.get("keyword")).toBe("会議室");
    expect(url.searchParams.has("category")).toBe(false);
  });

  it("keyword とカテゴリを一緒に指定すると、URL に両方が付く", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "プロジェクター");
    await user.click(screen.getByRole("combobox", { name: "カテゴリ" }));
    await user.click(await screen.findByRole("option", { name: "備品" }));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = pushedUrl();
    expect(url.searchParams.get("keyword")).toBe("プロジェクター");
    expect(url.searchParams.get("category")).toBe("EQUIPMENT");
  });

  it("keyword の前後の空白（半角・全角）は除いて URL に付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), ` 会議室${IDEOGRAPHIC_SPACE}`);
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedUrl().searchParams.get("keyword")).toBe("会議室");
  });

  it("keyword が空の場合: URL に keyword が付かない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedUrl().searchParams.has("keyword")).toBe(false);
  });

  it("keyword が半角スペースだけの場合: URL に keyword が付かない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedUrl().searchParams.has("keyword")).toBe(false);
  });

  it("keyword が全角スペースだけの場合: URL に keyword が付かない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), IDEOGRAPHIC_SPACE.repeat(2));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedUrl().searchParams.has("keyword")).toBe(false);
  });
});
