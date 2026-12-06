/// <reference types="vitest/globals" />
import { render, screen } from "@testing-library/react";
import { describe, it, expect, vi, beforeEach } from "vitest";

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

const EMPTY_PAGE = {
  content: [],
  totalElements: 0,
  totalPages: 0,
  number: 0,
  size: 20,
  first: true,
  last: true,
};

describe("ResourcesPage: keyword", () => {
  beforeEach(() => {
    listResourcesAction.mockReset();
    listResourcesAction.mockResolvedValue(EMPTY_PAGE);
  });

  it("URL の keyword を listResourcesAction に渡す", async () => {
    await ResourcesPage({ searchParams: Promise.resolve({ keyword: "会議" }) });

    expect(listResourcesAction).toHaveBeenCalledWith(expect.objectContaining({ keyword: "会議" }));
  });

  it("keyword がカテゴリと併用されても、両方を渡す", async () => {
    await ResourcesPage({
      searchParams: Promise.resolve({ keyword: "会議", category: "ROOM" }),
    });

    expect(listResourcesAction).toHaveBeenCalledWith(
      expect.objectContaining({ keyword: "会議", category: "ROOM" }),
    );
  });

  it("URL に keyword がなければ、keyword を渡さない", async () => {
    await ResourcesPage({ searchParams: Promise.resolve({}) });

    const args = listResourcesAction.mock.calls[0][0] as { keyword?: string };
    expect(args.keyword).toBeUndefined();
  });

  it("URL の keyword が、絞り込みフォームの入力欄の初期値になる", async () => {
    const ui = await ResourcesPage({ searchParams: Promise.resolve({ keyword: "会議" }) });
    render(ui);

    expect(screen.getByLabelText("キーワード")).toHaveValue("会議");
  });
});
