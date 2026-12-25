import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";

const push = vi.fn();
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

/** 直近の遷移先のクエリを返す。 */
function submittedQuery() {
  fireEvent.click(screen.getByRole("button", { name: "絞り込む" }));
  const url = push.mock.lastCall?.[0] as string;
  return Object.fromEntries(new URLSearchParams(url.split("?")[1]));
}

const keywordInput = () => screen.getByTestId("resource-filter-keyword-input");

describe("ResourceFilterForm のキーワード送信", () => {
  beforeAll(() => {
    // Radix Select が使う ResizeObserver は jsdom にない
    vi.stubGlobal(
      "ResizeObserver",
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      },
    );
  });

  afterEach(() => {
    cleanup();
    push.mockClear();
  });

  it("前後の空白（全角を含む）を除いて keyword を付与する", () => {
    render(<ResourceFilterForm />);
    fireEvent.change(keywordInput(), { target: { value: "\u3000会議室 " } });

    expect(submittedQuery()).toEqual({ keyword: "会議室" });
  });

  it("欄を空にして送信すると keyword が解除される", () => {
    render(<ResourceFilterForm defaultKeyword="会議室" />);
    fireEvent.change(keywordInput(), { target: { value: "" } });

    expect(submittedQuery()).toEqual({});
  });

  it("カテゴリ・期間と keyword を同時に付与する", () => {
    render(
      <ResourceFilterForm
        defaultCategory="ROOM"
        defaultKeyword="会議室"
        defaultFrom="2027-01-05T10:00"
        defaultTo="2027-01-05T11:00"
      />,
    );

    expect(submittedQuery()).toEqual({
      category: "ROOM",
      keyword: "会議室",
      from: "2027-01-05T10:00",
      to: "2027-01-05T11:00",
    });
  });
});
