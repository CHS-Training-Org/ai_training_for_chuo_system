/// <reference types="vitest/globals" />
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi, beforeEach } from "vitest";

const push = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

/** push に渡された URL から keyword を取り出す（keyword が無ければ null）。 */
function pushedKeyword(): string | null {
  const url = push.mock.calls.at(-1)?.[0] as string;
  return new URL(url, "http://localhost").searchParams.get("keyword");
}

describe("ResourceFilterForm: keyword", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("前後に空白のあるキーワードは、trim した keyword 付きの URL に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "  会議室  ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    expect(pushedKeyword()).toBe("会議室");
  });

  it("空欄で送信すると、keyword なしの URL に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.clear(screen.getByLabelText("キーワード"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    expect(pushedKeyword()).toBeNull();
  });

  it("空白のみで送信すると、keyword なしの URL に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedKeyword()).toBeNull();
  });

  it("defaultKeyword が入力欄の初期値になる", () => {
    render(<ResourceFilterForm defaultKeyword="プロジェクター" />);

    expect(screen.getByLabelText("キーワード")).toHaveValue("プロジェクター");
  });

  it("「リセット」で /resources に遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議室" />);

    await user.click(screen.getByRole("button", { name: "リセット" }));

    expect(push).toHaveBeenCalledWith("/resources");
  });
});
