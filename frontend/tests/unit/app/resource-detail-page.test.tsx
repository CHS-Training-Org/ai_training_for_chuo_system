/**
 * リソース詳細ページ（page.tsx）の、カレンダーの条件の受け渡しのテスト
 *
 * Server Component は描画せず、async 関数として直接 await する。Server Action はモックし、
 * getAvailabilityAction に渡った期間と、返ってきた要素の木にある AvailabilityCalendar の props を確かめる。
 *
 * 「今」は、UTC と日本時間で日付も週も分かれる時刻に固定する（NOW の定義を参照）。同じ日になる時刻だと、
 * ページが nowInTokyo() ではなく new Date() を使うように戻しても、テストが失敗しなくなる。
 */
import type { ReactElement, ReactNode } from "react";
import { isValidElement } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import ResourceDetailPage from "@/app/(authenticated)/resources/[id]/page";
import { AvailabilityCalendar } from "@/app/(authenticated)/resources/[id]/AvailabilityCalendar";
import { formatDate, formatLocalDateTime } from "@/lib/calendar";
import type { ResourceResponse } from "@/lib/types/api";
import { getAvailabilityAction, getResourceAction } from "@/server/actions/resources";
import { MOCK_RESOURCE_RESPONSE } from "../msw/handlers";

vi.mock("@/server/actions/resources", () => ({
  getResourceAction: vi.fn(),
  getAvailabilityAction: vi.fn(),
}));

const RESOURCE: ResourceResponse = { ...MOCK_RESOURCE_RESPONSE, category: "ROOM" };
const RESOURCE_ID = RESOURCE.id;

/**
 * 固定する「今」。UTC では 2026-12-12（土）16:00、日本時間では 2026-12-13（日）01:00 で、
 * 日曜始まりの週が UTC と日本時間で分かれる（UTC なら 12/06 始まり、日本時間なら 12/13 始まり）。
 */
const NOW = new Date("2026-12-12T16:00:00Z");
const SLOTS = [
  {
    reservationId: "550e8400-e29b-41d4-a716-446655440030",
    startAt: "2026-12-14T10:00:00",
    endAt: "2026-12-14T12:00:00",
  },
];

/** 要素の木から、条件に合う最初の要素を探す（描画はしない） */
function findElement(
  node: ReactNode,
  predicate: (element: ReactElement) => boolean,
): ReactElement | undefined {
  if (Array.isArray(node)) {
    for (const child of node) {
      const found = findElement(child, predicate);
      if (found) return found;
    }
    return undefined;
  }
  if (!isValidElement(node)) return undefined;
  if (predicate(node)) return node;
  return findElement((node.props as { children?: ReactNode }).children, predicate);
}

function findCalendar(tree: ReactNode) {
  return findElement(tree, (element) => element.type === AvailabilityCalendar);
}

/** カレンダーの props を取り出す。要素がなければテストを失敗させる */
function calendarProps<T>(tree: ReactNode): T {
  const element = findCalendar(tree);
  if (!element) throw new Error("AvailabilityCalendar が要素の木にありません");
  return element.props as T;
}

async function renderPage(query: { view?: string; date?: string } = {}) {
  return ResourceDetailPage({
    params: Promise.resolve({ id: RESOURCE_ID }),
    searchParams: Promise.resolve(query),
  });
}

beforeEach(() => {
  vi.useFakeTimers();
  vi.setSystemTime(NOW);
  vi.mocked(getResourceAction).mockResolvedValue(RESOURCE);
  vi.mocked(getAvailabilityAction).mockResolvedValue(SLOTS);
});

afterEach(() => {
  vi.useRealTimers();
  vi.clearAllMocks();
});

describe("ResourceDetailPage のカレンダーの条件", () => {
  it("クエリがなければ、今日（日本時間）を含む週の週表示で、その週を照会する", async () => {
    const tree = await renderPage();

    // 日本時間では 12/13（日）なので、その週（12/13〜12/19）を照会する。UTC なら 12/06 始まりの週になる
    expect(getAvailabilityAction).toHaveBeenCalledWith(
      RESOURCE_ID,
      "2026-12-13T00:00:00",
      "2026-12-20T00:00:00",
    );
    const props = calendarProps<{
      view: string;
      date: Date;
      now: Date;
      slots: unknown[];
      isActive: boolean;
      resourceId: string;
    }>(tree);
    expect(props.view).toBe("week");
    expect(formatDate(props.date)).toBe("2026-12-13");
    // カレンダーに渡す「今」（過去の枠の判定に使う）も、日本時間の壁時計であること
    expect(formatLocalDateTime(props.now)).toBe("2026-12-13T01:00");
    expect(props.slots).toEqual(SLOTS);
    expect(props.isActive).toBe(RESOURCE.isActive);
    expect(props.resourceId).toBe(RESOURCE_ID);
  });

  it("週表示と基準日のクエリに合わせて、その週を照会する", async () => {
    await renderPage({ view: "week", date: "2026-12-28" });

    expect(getAvailabilityAction).toHaveBeenCalledWith(
      RESOURCE_ID,
      "2026-12-27T00:00:00",
      "2027-01-03T00:00:00",
    );
  });

  it("月表示のクエリでは、グリッド全体（前後の週を含む）を照会する", async () => {
    const tree = await renderPage({ view: "month", date: "2026-12-14" });

    expect(getAvailabilityAction).toHaveBeenCalledWith(
      RESOURCE_ID,
      "2026-11-29T00:00:00",
      "2027-01-03T00:00:00",
    );
    expect(calendarProps<{ view: string }>(tree).view).toBe("month");
  });

  it("不正なクエリは無視して、週表示・今日にする", async () => {
    const tree = await renderPage({ view: "year", date: "2026-02-30" });

    expect(getAvailabilityAction).toHaveBeenCalledWith(
      RESOURCE_ID,
      "2026-12-13T00:00:00",
      "2026-12-20T00:00:00",
    );
    const props = calendarProps<{ view: string; date: Date }>(tree);
    expect(props.view).toBe("week");
    expect(formatDate(props.date)).toBe("2026-12-13");
  });

  it("空き状況リスト用の当日〜7 日後の照会は、これまでどおり行う", async () => {
    await renderPage();

    // カレンダー用と、リスト用の 2 回
    expect(getAvailabilityAction).toHaveBeenCalledTimes(2);
  });

  it("空き照会が失敗しても、ページは返り、カレンダーの位置に取得失敗を示す", async () => {
    vi.mocked(getAvailabilityAction).mockRejectedValue(new Error("boom"));

    const tree = await renderPage();

    expect(findCalendar(tree)).toBeUndefined();
    expect(
      findElement(
        tree,
        (element) =>
          (element.props as { "data-testid"?: string })["data-testid"] ===
          "availability-calendar-error",
      ),
    ).toBeDefined();
  });
});
