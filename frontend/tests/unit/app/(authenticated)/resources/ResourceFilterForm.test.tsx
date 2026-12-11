/**
 * ResourceFilterForm（リソース一覧のフィルタフォーム）のコンポーネントテスト
 * screen-spec.md §/resources のキーワード入力欄の仕様に準拠。
 * next/navigation をモックし、送信時に遷移する URL（router.push の引数）を検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

/** router.push に渡された最後の URL を解析して返す。 */
function lastPushedUrl() {
  const call = push.mock.calls.at(-1);
  expect(call).toBeDefined();
  return new URL(call![0] as string, "http://localhost");
}

describe("ResourceFilterForm", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("キーワード入力欄が表示される", () => {
    render(<ResourceFilterForm />);
    expect(screen.getByLabelText("キーワード")).toBeInTheDocument();
    expect(screen.getByTestId("resource-filter-keyword-input")).toBeInTheDocument();
  });

  it("defaultKeyword が入力欄に復元される", () => {
    render(<ResourceFilterForm defaultKeyword="会議室" />);
    expect(screen.getByLabelText("キーワード")).toHaveValue("会議室");
  });

  it("入力したキーワードを「絞り込む」の送信時に keyword として URL に付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "会議室");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = lastPushedUrl();
    expect(url.pathname).toBe("/resources");
    expect(url.searchParams.get("keyword")).toBe("会議室");
  });

  it("キーワードの前後の空白は除去して付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "  会議室 3F  ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedUrl().searchParams.get("keyword")).toBe("会議室 3F");
  });

  it("キーワードの前後の全角空白（U+3000）も除去して付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "\u3000会議室\u3000");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedUrl().searchParams.get("keyword")).toBe("会議室");
  });

  it("全角空白のみのキーワードは keyword を付けない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "\u3000\u3000");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedUrl().searchParams.has("keyword")).toBe(false);
  });

  it("キーワード欄を空にして送信すると keyword を付けない（条件の解除）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.clear(screen.getByLabelText("キーワード"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedUrl().searchParams.has("keyword")).toBe(false);
  });

  it("空白のみのキーワードは keyword を付けない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedUrl().searchParams.has("keyword")).toBe(false);
  });

  it("キーワードと空き確認の期間を同時に付けられる", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "プロジェクター");
    fireEvent.change(screen.getByLabelText("開始日時"), { target: { value: "2025-06-02T09:00" } });
    fireEvent.change(screen.getByLabelText("終了日時"), { target: { value: "2025-06-02T11:00" } });
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = lastPushedUrl();
    expect(url.searchParams.get("keyword")).toBe("プロジェクター");
    expect(url.searchParams.get("from")).toBe("2025-06-02T09:00");
    expect(url.searchParams.get("to")).toBe("2025-06-02T11:00");
  });

  it("「リセット」で条件なしの一覧（/resources）に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.click(screen.getByRole("button", { name: "リセット" }));

    expect(push).toHaveBeenCalledWith("/resources");
  });
});
