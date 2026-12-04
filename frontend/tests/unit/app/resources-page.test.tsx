/**
 * リソース一覧ページ（page.tsx）の、URL の条件の受け渡しのテスト
 *
 * Server Component は描画せず、async 関数として直接 await する。Server Action はモックし、
 * listResourcesAction に渡った引数と、返ってきた要素の木にある ResourceFilterForm の props / key を確かめる。
 */
import type { ReactElement, ReactNode } from "react";
import { isValidElement } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import ResourcesPage from "@/app/(authenticated)/resources/page";
import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";
import { getProfileAction } from "@/server/actions/auth";
import { listResourcesAction } from "@/server/actions/resources";

vi.mock("@/server/actions/resources", () => ({ listResourcesAction: vi.fn() }));
vi.mock("@/server/actions/auth", () => ({ getProfileAction: vi.fn() }));

const emptyPage = {
  content: [],
  number: 0,
  totalPages: 0,
  totalElements: 0,
  first: true,
  last: true,
};

/** 要素の木から、指定した型の最初の要素を探す（描画はしない） */
function findElement(node: ReactNode, type: unknown): ReactElement | undefined {
  if (Array.isArray(node)) {
    for (const child of node) {
      const found = findElement(child, type);
      if (found) return found;
    }
    return undefined;
  }
  if (!isValidElement(node)) return undefined;
  if (node.type === type) return node;
  return findElement((node.props as { children?: ReactNode }).children, type);
}

async function renderPage(searchParams: Record<string, string>) {
  const element = await ResourcesPage({ searchParams: Promise.resolve(searchParams) });
  const form = findElement(element, ResourceFilterForm);
  if (!form) throw new Error("ResourceFilterForm が見つからない");
  return form;
}

describe("ResourcesPage の条件の受け渡し", () => {
  beforeEach(() => {
    vi.mocked(listResourcesAction)
      .mockReset()
      .mockResolvedValue(emptyPage as never);
    vi.mocked(getProfileAction)
      .mockReset()
      .mockResolvedValue({ role: "MEMBER" } as never);
  });

  it("URL の keyword を listResourcesAction に渡す", async () => {
    await renderPage({ keyword: "会議" });

    expect(listResourcesAction).toHaveBeenCalledWith(expect.objectContaining({ keyword: "会議" }));
  });

  it("keyword が URL にないとき、keyword は undefined のまま渡す", async () => {
    await renderPage({ category: "ROOM" });

    expect(listResourcesAction).toHaveBeenCalledWith(
      expect.objectContaining({ category: "ROOM", keyword: undefined }),
    );
  });

  it("URL の keyword を ResourceFilterForm の defaultKeyword に渡す", async () => {
    const form = await renderPage({ keyword: "会議" });

    expect((form.props as { defaultKeyword?: string }).defaultKeyword).toBe("会議");
  });

  it("keyword が違えば ResourceFilterForm の key も違う（条件が変わるとフォームを作り直す）", async () => {
    const withKeyword = await renderPage({ keyword: "会議" });
    const withoutKeyword = await renderPage({});

    expect(withKeyword.key).not.toBeNull();
    expect(withKeyword.key).not.toBe(withoutKeyword.key);
  });

  it("条件が同じなら ResourceFilterForm の key も同じ（ページ送りで作り直さない）", async () => {
    const first = await renderPage({ keyword: "会議", page: "0" });
    const second = await renderPage({ keyword: "会議", page: "1" });

    expect(first.key).toBe(second.key);
  });
});
