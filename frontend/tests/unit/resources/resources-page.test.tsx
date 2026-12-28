/**
 * リソース一覧ページのテスト（0 件メッセージ、キーワードの受け渡し、フォームの作り直し）
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

const listResourcesAction = vi.fn();
vi.mock("@/server/actions/resources", () => ({ listResourcesAction }));
vi.mock("@/server/actions/auth", () => ({
  getProfileAction: vi.fn().mockResolvedValue({ role: "MEMBER" }),
}));

const { default: ResourcesPage } = await import("@/app/(authenticated)/resources/page");

type Params = { keyword?: string; from?: string; to?: string };

const PERIOD = { from: "2030-01-01T09:00", to: "2030-01-01T10:00" };

/** サーバーコンポーネントを実行して、描画する要素を返す。 */
const page = (params: Params) => ResourcesPage({ searchParams: Promise.resolve(params) });

describe("ResourcesPage", () => {
  beforeEach(() => {
    cleanup();
    listResourcesAction.mockReset().mockResolvedValue({
      content: [],
      number: 0,
      totalPages: 0,
      totalElements: 0,
      first: true,
      last: true,
    });
  });

  it.each<[string, Params, string]>([
    ["条件なし", {}, "リソースがありません。"],
    ["期間のみ", PERIOD, "指定した時間帯に空きのあるリソースがありません。"],
    ["キーワードのみ", { keyword: "会議" }, "「会議」に一致するリソースがありません。"],
    [
      "キーワードと期間",
      { keyword: "会議", ...PERIOD },
      "「会議」に一致し、指定した時間帯に空きのあるリソースがありません。",
    ],
    ["空白だけのキーワード", { keyword: "  " }, "リソースがありません。"],
  ])("0 件のメッセージ：%s", async (_name, params, message) => {
    render(await page(params));

    expect(screen.getByText(message, { exact: true })).toBeInTheDocument();
  });

  it("URL の keyword を一覧の取得に渡す", async () => {
    render(await page({ keyword: "会議" }));

    expect(listResourcesAction).toHaveBeenCalledWith(expect.objectContaining({ keyword: "会議" }));
  });

  it("URL の条件が変わると、入力欄を新しい初期値で作り直す（リセット・戻る操作）", async () => {
    const view = render(await page({ keyword: "会議" }));
    // 利用者が触った入力欄は、defaultValue を差し替えるだけでは値が変わらない
    fireEvent.change(screen.getByLabelText("キーワード"), { target: { value: "入力中" } });

    view.rerender(await page({}));

    expect(screen.getByLabelText("キーワード")).toHaveValue("");
  });
});
