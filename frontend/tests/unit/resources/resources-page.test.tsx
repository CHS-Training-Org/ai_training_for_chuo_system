/**
 * リソース一覧ページ（Server Component）のテスト。
 * keyword の受け渡しと、0 件時の文言の出し分けを検証する。
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";

const listResourcesActionMock = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
  redirect: vi.fn(),
}));
vi.mock("next/link", () => ({
  default: ({ href, children, ...rest }: { href: string; children: React.ReactNode }) => (
    <a href={href} {...rest}>
      {children}
    </a>
  ),
}));
vi.mock("@/server/actions/resources", () => ({
  listResourcesAction: (...args: unknown[]) => listResourcesActionMock(...args),
}));
vi.mock("@/server/actions/auth", () => ({
  getProfileAction: vi.fn().mockResolvedValue({ role: "MEMBER" }),
}));

const { default: ResourcesPage } = await import("@/app/(authenticated)/resources/page");

const EMPTY_PAGE = {
  content: [],
  totalElements: 0,
  totalPages: 0,
  number: 0,
  size: 20,
  first: true,
  last: true,
};

async function renderPage(searchParams: Record<string, string>) {
  const ui = await ResourcesPage({ searchParams: Promise.resolve(searchParams) });
  render(ui);
}

describe("ResourcesPage: 0 件時の文言と keyword の受け渡し", () => {
  beforeEach(() => {
    listResourcesActionMock.mockReset();
    listResourcesActionMock.mockResolvedValue(EMPTY_PAGE);
  });

  it("条件なしで 0 件のときは「リソースがありません。」", async () => {
    await renderPage({});

    expect(screen.getByText("リソースがありません。")).toBeInTheDocument();
  });

  it("キーワードを指定して 0 件のときは「条件に一致するリソースがありません。」", async () => {
    await renderPage({ keyword: "会議" });

    expect(screen.getByText("条件に一致するリソースがありません。")).toBeInTheDocument();
    expect(screen.queryByText("リソースがありません。")).not.toBeInTheDocument();
  });

  it("空白だけのキーワードも指定ありとして扱い、条件一致なしの文言になる", async () => {
    await renderPage({ keyword: " " });

    expect(screen.getByText("条件に一致するリソースがありません。")).toBeInTheDocument();
  });

  it("期間を指定して 0 件のときも「条件に一致するリソースがありません。」", async () => {
    await renderPage({ from: "2025-06-02T09:00", to: "2025-06-02T11:00" });

    expect(screen.getByText("条件に一致するリソースがありません。")).toBeInTheDocument();
  });

  it("keyword を listResourcesAction にそのまま渡し、入力欄の初期値にする", async () => {
    await renderPage({ keyword: "会議" });

    expect(listResourcesActionMock).toHaveBeenCalledWith(
      expect.objectContaining({ keyword: "会議" }),
    );
    expect(screen.getByTestId("resource-filter-keyword-input")).toHaveValue("会議");
  });
});
