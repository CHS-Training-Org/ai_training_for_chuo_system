import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import ResourcesPage from "@/app/(authenticated)/resources/page";

const listResourcesAction = vi.fn(async (_params: unknown) => ({
  content: [],
  totalElements: 0,
  totalPages: 0,
  number: 0,
  first: true,
  last: true,
}));

vi.mock("@/server/actions/resources", () => ({
  listResourcesAction: (params: unknown) => listResourcesAction(params),
}));
vi.mock("@/server/actions/auth", () => ({
  getProfileAction: async () => ({ role: "MEMBER" }),
}));
// フォームの挙動は resource-filter-form.test.tsx で検証する
vi.mock("@/app/(authenticated)/resources/ResourceFilterForm", () => ({
  ResourceFilterForm: () => null,
}));

async function renderPage(searchParams: Record<string, string>) {
  render(await ResourcesPage({ searchParams: Promise.resolve(searchParams) }));
}

const period = { from: "2027-01-05T10:00", to: "2027-01-05T11:00" };
const KEYWORD_MESSAGE = "条件に一致するリソースがありません。";
const PERIOD_MESSAGE = "指定した時間帯に空きのあるリソースがありません。";
const DEFAULT_MESSAGE = "リソースがありません。";

describe("ResourcesPage のキーワード検索", () => {
  afterEach(() => {
    cleanup();
    listResourcesAction.mockClear();
  });

  it("URL の keyword を一覧取得に渡す", async () => {
    await renderPage({ keyword: "会議室" });

    expect(listResourcesAction).toHaveBeenCalledWith(
      expect.objectContaining({ keyword: "会議室" }),
    );
  });

  it.each([
    ["キーワードのみ", { keyword: "会議室" }, KEYWORD_MESSAGE],
    ["キーワードと期間", { keyword: "会議室", ...period }, KEYWORD_MESSAGE],
    ["期間のみ", period, PERIOD_MESSAGE],
    ["空白だけのキーワード", { keyword: "\u3000 " }, DEFAULT_MESSAGE],
    ["指定なし", {}, DEFAULT_MESSAGE],
  ])("0 件時の表示: %s", async (_name, searchParams, message) => {
    await renderPage(searchParams as Record<string, string>);

    expect(screen.getByText(message)).toBeDefined();
  });
});
