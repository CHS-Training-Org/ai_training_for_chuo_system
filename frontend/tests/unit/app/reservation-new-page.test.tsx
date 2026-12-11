/**
 * 予約申請ページ（page.tsx）とフォームの、開始・終了日時の初期値のテスト
 *
 * ページ: Server Component は描画せず、async 関数として直接 await し、ReservationForm の props を確かめる。
 * フォーム: 描画して、開始日時と終了日時の入力欄の初期値を確かめる。
 */
import type { ReactElement, ReactNode } from "react";
import { isValidElement } from "react";
import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import ReservationNewPage from "@/app/(authenticated)/reservations/new/page";
import { ReservationForm } from "@/app/(authenticated)/reservations/new/ReservationForm";
import type { ResourceResponse } from "@/lib/types/api";
import { listResourcesAction } from "@/server/actions/resources";
import { MOCK_RESOURCE_RESPONSE } from "../msw/handlers";

vi.mock("@/server/actions/resources", () => ({ listResourcesAction: vi.fn() }));
vi.mock("@/server/actions/reservations", () => ({ createReservationAction: vi.fn() }));
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn() }),
}));

const RESOURCE: ResourceResponse = { ...MOCK_RESOURCE_RESPONSE, category: "ROOM" };
const RESOURCE_ID = RESOURCE.id;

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

async function formProps(query: Record<string, string | undefined>) {
  const tree = await ReservationNewPage({ searchParams: Promise.resolve(query) });
  return findElement(tree, ReservationForm)?.props as {
    defaultResourceId?: string;
    defaultStartAt?: string;
    defaultEndAt?: string;
  };
}

beforeEach(() => {
  vi.mocked(listResourcesAction).mockResolvedValue({
    content: [RESOURCE],
    number: 0,
    size: 20,
    totalPages: 1,
    totalElements: 1,
    first: true,
    last: true,
  });
});

describe("ReservationNewPage の初期値の受け渡し", () => {
  it("妥当な startAt と endAt を、ReservationForm に渡す", async () => {
    const props = await formProps({
      resourceId: RESOURCE_ID,
      startAt: "2026-12-14T10:00",
      endAt: "2026-12-14T11:00",
    });

    expect(props.defaultResourceId).toBe(RESOURCE_ID);
    expect(props.defaultStartAt).toBe("2026-12-14T10:00");
    expect(props.defaultEndAt).toBe("2026-12-14T11:00");
  });

  it("クエリがなければ、日時の初期値は渡さない", async () => {
    const props = await formProps({ resourceId: RESOURCE_ID });

    expect(props.defaultStartAt).toBeUndefined();
    expect(props.defaultEndAt).toBeUndefined();
  });

  it("形式が不正な値は無視する", async () => {
    const props = await formProps({
      resourceId: RESOURCE_ID,
      startAt: "2026-12-14 10:00",
      endAt: "2026-12-14T25:00",
    });

    expect(props.defaultStartAt).toBeUndefined();
    expect(props.defaultEndAt).toBeUndefined();
  });

  it("startAt だけが妥当なら、startAt だけを渡す", async () => {
    const props = await formProps({ startAt: "2026-12-14T10:00", endAt: "invalid" });

    expect(props.defaultStartAt).toBe("2026-12-14T10:00");
    expect(props.defaultEndAt).toBeUndefined();
  });
});

describe("ReservationForm の開始・終了日時の初期値", () => {
  it("defaultStartAt と defaultEndAt を、入力欄の初期値にする", () => {
    render(
      <ReservationForm
        resources={[RESOURCE]}
        defaultResourceId={RESOURCE_ID}
        defaultStartAt="2026-12-14T10:00"
        defaultEndAt="2026-12-14T11:00"
      />,
    );

    expect(screen.getByLabelText("開始日時 *")).toHaveValue("2026-12-14T10:00");
    expect(screen.getByLabelText("終了日時 *")).toHaveValue("2026-12-14T11:00");
  });

  it("初期値がなければ、これまでどおり空欄になる", () => {
    render(<ReservationForm resources={[RESOURCE]} />);

    expect(screen.getByLabelText("開始日時 *")).toHaveValue("");
    expect(screen.getByLabelText("終了日時 *")).toHaveValue("");
  });
});
