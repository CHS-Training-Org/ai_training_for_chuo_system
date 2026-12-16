/**
 * ResourceFilterForm のコンポーネントテスト。
 * キーワード入力欄の値が、送信時に URL パラメータ `keyword` として付与されること
 * （空文字のときは付かず、空白は trim されないこと）を検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const pushMock = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: pushMock }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

/** router.push に渡された URL から、クエリパラメータを取り出す。 */
function lastPushedParams(): URLSearchParams {
  const url = pushMock.mock.calls.at(-1)?.[0] as string;
  return new URL(url, "http://localhost").searchParams;
}

describe("ResourceFilterForm: キーワード", () => {
  beforeEach(() => {
    pushMock.mockClear();
  });

  it("キーワード入力欄がフォームに表示される", () => {
    render(<ResourceFilterForm />);

    expect(screen.getByTestId("resource-filter-keyword-input")).toBeInTheDocument();
    expect(screen.getByLabelText("キーワード")).toBeInTheDocument();
  });

  it("defaultKeyword が入力欄の初期値になる", () => {
    render(<ResourceFilterForm defaultKeyword="会議" />);

    expect(screen.getByTestId("resource-filter-keyword-input")).toHaveValue("会議");
  });

  it("キーワードを入力して送信すると、keyword が URL パラメータに付く", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-keyword-input"), "会議");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushMock).toHaveBeenCalledTimes(1);
    expect(lastPushedParams().get("keyword")).toBe("会議");
  });

  it("キーワードを空にして送信すると、keyword は URL パラメータに付かない（条件解除）", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    await user.clear(screen.getByTestId("resource-filter-keyword-input"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushMock).toHaveBeenCalledTimes(1);
    expect(lastPushedParams().has("keyword")).toBe(false);
  });

  it("空白を含むキーワードは trim されずに付く", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-keyword-input"), " 会議 ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedParams().get("keyword")).toBe(" 会議 ");
  });

  it("空白だけのキーワードも、未指定にならず付く", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByTestId("resource-filter-keyword-input"), " ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(lastPushedParams().get("keyword")).toBe(" ");
  });

  it("リセットすると、キーワードを含むすべての条件が消える", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    await user.click(screen.getByRole("button", { name: "リセット" }));

    expect(pushMock).toHaveBeenCalledWith("/resources");
  });
});
