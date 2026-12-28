/**
 * ResourceFilterForm の送信処理のユニットテスト。
 */
import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

/** 直近の遷移先のクエリを返す */
function pushedParams() {
  return new URL(push.mock.lastCall?.[0] as string, "http://localhost").searchParams;
}

describe("ResourceFilterForm", () => {
  afterEach(() => {
    cleanup();
    push.mockClear();
  });

  it("キーワードを入力して送信すると、前後の空白を除いて keyword を付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm />);

    await user.type(screen.getByLabelText("キーワード"), " 会議 ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedParams().get("keyword")).toBe("会議");
  });

  it("キーワードを空にして送信すると keyword を外し、他の条件は残す", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultCategory="ROOM" defaultKeyword="会議" />);

    await user.clear(screen.getByLabelText("キーワード"));
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(pushedParams().has("keyword")).toBe(false);
    expect(pushedParams().get("category")).toBe("ROOM");
  });
});
