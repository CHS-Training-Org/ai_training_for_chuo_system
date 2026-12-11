/**
 * リソース一覧ページ（page.tsx）のテスト
 * screen-spec.md §/resources のキーワード入力欄の仕様に準拠。
 * async Server Component を関数として呼び、返った JSX を描画して検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

const listResourcesAction = vi.fn();
vi.mock("@/server/actions/resources", () => ({
  listResourcesAction: (...args: unknown[]) => listResourcesAction(...args),
}));

vi.mock("@/server/actions/auth", () => ({
  getProfileAction: async () => ({ role: "MEMBER" }),
}));

const { default: ResourcesPage } = await import("@/app/(authenticated)/resources/page");

type Params = {
  category?: string;
  keyword?: string;
  from?: string;
  to?: string;
  page?: string;
};

/** searchParams を渡して async Server Component を解決し、描画可能な JSX を返す。 */
async function renderPage(params: Params) {
  return await ResourcesPage({ searchParams: Promise.resolve(params) });
}

describe("ResourcesPage", () => {
  beforeEach(() => {
    listResourcesAction.mockReset();
    listResourcesAction.mockResolvedValue({
      content: [],
      number: 0,
      totalPages: 0,
      totalElements: 0,
      first: true,
      last: true,
    });
  });

  describe("keyword の受け渡し", () => {
    it("searchParams.keyword を listResourcesAction に渡す", async () => {
      render(await renderPage({ keyword: "会議室" }));

      expect(listResourcesAction).toHaveBeenCalledTimes(1);
      expect(listResourcesAction).toHaveBeenCalledWith(
        expect.objectContaining({ keyword: "会議室" }),
      );
    });

    it("keyword が無いときは keyword を渡さない（undefined）", async () => {
      render(await renderPage({ category: "ROOM" }));

      const arg = listResourcesAction.mock.calls[0][0];
      expect(arg.keyword).toBeUndefined();
      expect(arg.category).toBe("ROOM");
    });
  });

  describe("入力欄の復元", () => {
    it("searchParams.keyword が入力欄に復元される", async () => {
      render(await renderPage({ keyword: "会議室" }));

      expect(screen.getByLabelText("キーワード")).toHaveValue("会議室");
    });

    it("keyword が無いときは入力欄が空", async () => {
      render(await renderPage({}));

      expect(screen.getByLabelText("キーワード")).toHaveValue("");
    });
  });

  describe("検索条件が変わったときの入力欄のリセット（key）", () => {
    it("keyword が変わると、入力途中の文字が消えて新しい keyword になる", async () => {
      const user = userEvent.setup();
      const { rerender } = render(await renderPage({ keyword: "会議室" }));

      // 入力途中の文字を残した状態にする
      await user.type(screen.getByLabelText("キーワード"), "追記");
      expect(screen.getByLabelText("キーワード")).toHaveValue("会議室追記");

      rerender(await renderPage({ keyword: "備品" }));

      expect(screen.getByLabelText("キーワード")).toHaveValue("備品");
    });

    it("keyword を外す（リセット）と、入力途中の文字が消えて空になる", async () => {
      const user = userEvent.setup();
      const { rerender } = render(await renderPage({}));

      await user.type(screen.getByLabelText("キーワード"), "未送信の入力");
      expect(screen.getByLabelText("キーワード")).toHaveValue("未送信の入力");

      // 条件が変わった（keyword あり → なし）場合も作り直される
      rerender(await renderPage({ keyword: "会議室" }));
      expect(screen.getByLabelText("キーワード")).toHaveValue("会議室");
      rerender(await renderPage({}));

      expect(screen.getByLabelText("キーワード")).toHaveValue("");
    });

    it("category だけが変わっても入力途中の文字が消える", async () => {
      const user = userEvent.setup();
      const { rerender } = render(await renderPage({ category: "ROOM" }));

      await user.type(screen.getByLabelText("キーワード"), "途中");
      expect(screen.getByLabelText("キーワード")).toHaveValue("途中");

      rerender(await renderPage({ category: "EQUIPMENT" }));

      expect(screen.getByLabelText("キーワード")).toHaveValue("");
    });
  });
});
