import { render, screen, cleanup } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

const { ResourceFilterForm } = await import("@/app/(authenticated)/resources/ResourceFilterForm");

beforeEach(() => {
  push.mockReset();
});

afterEach(() => {
  cleanup();
});

describe("ResourceFilterForm: キーワード検索", () => {
  it("キーワードを入力して「絞り込む」を押すと keyword を URL に付与して遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "会議");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledTimes(1);
    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.pathname).toBe("/resources");
    expect(url.searchParams.get("keyword")).toBe("会議");
  });

  it("キーワードの前後の空白を除去して URL に付与する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "  会議室 ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.searchParams.get("keyword")).toBe("会議室");
  });

  it("キーワード欄を空にして「絞り込む」を押すと keyword を URL から外す", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    expect(screen.getByLabelText("キーワード")).toHaveValue("会議");
    await user.clear(screen.getByLabelText("キーワード"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.searchParams.has("keyword")).toBe(false);
  });

  it("空白のみのキーワードは keyword を付与しない", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "   ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.searchParams.has("keyword")).toBe(false);
  });

  it("キーワードと空き確認の期間を同時に URL へ付与する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), "会議");
    await user.type(screen.getByLabelText("開始日時"), "2025-06-01T09:00");
    await user.type(screen.getByLabelText("終了日時"), "2025-06-01T18:00");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    const url = new URL(push.mock.calls[0][0] as string, "http://localhost");
    expect(url.searchParams.get("keyword")).toBe("会議");
    expect(url.searchParams.get("from")).toBe("2025-06-01T09:00");
    expect(url.searchParams.get("to")).toBe("2025-06-01T18:00");
  });

  it("「リセット」を押すとすべての条件を外して /resources へ遷移する", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultKeyword="会議" />);

    await user.click(screen.getByRole("button", { name: "リセット" }));

    expect(push).toHaveBeenCalledWith("/resources");
  });
});
