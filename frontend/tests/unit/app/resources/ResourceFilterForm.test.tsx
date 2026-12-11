/**
 * ResourceFilterForm のコンポーネントテスト
 * screen-spec.md §/resources キーワード入力欄 準拠。
 *
 * next/navigation の useRouter をモックし、「絞り込む」送信時に router.push へ渡る URL を検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const { push } = vi.hoisted(() => ({ push: vi.fn() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";

/** router.push に渡された URL を、パスとクエリに分けて返す。 */
function lastPushedUrl() {
  expect(push).toHaveBeenCalledTimes(1);
  const pushed = push.mock.calls[0][0] as string;
  const url = new URL(pushed, "http://localhost");
  return { pathname: url.pathname, searchParams: url.searchParams };
}

describe("ResourceFilterForm", () => {
  beforeEach(() => {
    push.mockClear();
  });

  describe("キーワードの送信", () => {
    it("キーワードを入れて「絞り込む」を押すと、keyword が URL に付く", async () => {
      const user = userEvent.setup();
      render(<ResourceFilterForm />);

      await user.type(screen.getByLabelText("キーワード"), "会議");
      await user.click(screen.getByRole("button", { name: "絞り込む" }));

      const { pathname, searchParams } = lastPushedUrl();
      expect(pathname).toBe("/resources");
      expect(searchParams.get("keyword")).toBe("会議");
    });

    it("前後の空白（半角・全角）は除去して付与する", async () => {
      const user = userEvent.setup();
      render(<ResourceFilterForm />);

      await user.type(screen.getByLabelText("キーワード"), " 　会議 室　 ");
      await user.click(screen.getByRole("button", { name: "絞り込む" }));

      // 前後は除去し、途中の空白はそのまま残す
      expect(lastPushedUrl().searchParams.get("keyword")).toBe("会議 室");
    });

    it.each([
      ["半角スペースのみ", " "],
      ["半角スペース複数", "   "],
      ["全角スペースのみ", "　"],
      ["半角と全角の混在", " 　 "],
    ])("空白のみ（%s）で送信すると、keyword が付かない", async (_label, value) => {
      const user = userEvent.setup();
      render(<ResourceFilterForm />);

      await user.type(screen.getByLabelText("キーワード"), value);
      await user.click(screen.getByRole("button", { name: "絞り込む" }));

      const { pathname, searchParams } = lastPushedUrl();
      expect(pathname).toBe("/resources");
      expect(searchParams.has("keyword")).toBe(false);
    });

    it("空欄で送信しても、keyword が付かない", async () => {
      const user = userEvent.setup();
      render(<ResourceFilterForm />);

      await user.click(screen.getByRole("button", { name: "絞り込む" }));

      expect(lastPushedUrl().searchParams.has("keyword")).toBe(false);
    });
  });

  describe("初期値", () => {
    it("defaultKeyword が、キーワード入力欄の初期値になる", () => {
      render(<ResourceFilterForm defaultKeyword="プロジェクター" />);

      expect(screen.getByLabelText("キーワード")).toHaveValue("プロジェクター");
    });

    it("defaultKeyword を渡さなければ、入力欄は空になる", () => {
      render(<ResourceFilterForm />);

      expect(screen.getByLabelText("キーワード")).toHaveValue("");
    });

    it("defaultKeyword の値は、そのまま送信すると keyword として付く（リロード後も値が残る）", async () => {
      const user = userEvent.setup();
      render(<ResourceFilterForm defaultKeyword="プロジェクター" />);

      await user.click(screen.getByRole("button", { name: "絞り込む" }));

      expect(lastPushedUrl().searchParams.get("keyword")).toBe("プロジェクター");
    });
  });
});
