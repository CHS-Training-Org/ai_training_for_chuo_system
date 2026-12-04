/**
 * ResourceFilterForm の送信時の URL 組み立てのコンポーネントテスト
 *
 * キーワードの前後の空白（半角・全角）を除くこと、空や空白だけなら keyword を URL に付けないことを検証する。
 * next/navigation はモックし、router.push に渡された URL を確かめる。
 */
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ResourceFilterForm } from "@/app/(authenticated)/resources/ResourceFilterForm";

const push = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  useSearchParams: () => new URLSearchParams(),
}));

async function submitWithKeyword(keyword: string) {
  const user = userEvent.setup();
  render(<ResourceFilterForm />);
  const input = screen.getByTestId("resource-filter-keyword-input");
  if (keyword) await user.type(input, keyword);
  await user.click(screen.getByRole("button", { name: "絞り込む" }));
}

describe("ResourceFilterForm の送信", () => {
  beforeEach(() => {
    push.mockClear();
  });

  it("キーワードの前後の半角空白を除いて keyword を付ける", async () => {
    await submitWithKeyword("  会議室  ");

    expect(push).toHaveBeenCalledTimes(1);
    expect(push).toHaveBeenCalledWith("/resources?keyword=%E4%BC%9A%E8%AD%B0%E5%AE%A4");
  });

  it("キーワードの前後の全角空白を除いて keyword を付ける", async () => {
    await submitWithKeyword("　会議室　");

    expect(push).toHaveBeenCalledWith("/resources?keyword=%E4%BC%9A%E8%AD%B0%E5%AE%A4");
  });

  it("キーワードが空欄なら keyword を付けない", async () => {
    await submitWithKeyword("");

    expect(push).toHaveBeenCalledWith("/resources?");
  });

  it.each([
    ["半角空白だけ", "   "],
    ["全角空白だけ", "　　"],
  ])("キーワードが%sなら keyword を付けない", async (_label, keyword) => {
    await submitWithKeyword(keyword);

    expect(push).toHaveBeenCalledWith("/resources?");
  });

  it("キーワード中の空白は残す", async () => {
    await submitWithKeyword(" 会議室 A ");

    expect(push).toHaveBeenCalledWith("/resources?keyword=%E4%BC%9A%E8%AD%B0%E5%AE%A4+A");
  });

  it("カテゴリと同時に指定したとき、両方を付ける", async () => {
    const user = userEvent.setup();
    render(<ResourceFilterForm defaultCategory="ROOM" />);
    await user.type(screen.getByTestId("resource-filter-keyword-input"), " 会議室 ");
    await user.click(screen.getByRole("button", { name: "絞り込む" }));

    expect(push).toHaveBeenCalledWith(
      "/resources?category=ROOM&keyword=%E4%BC%9A%E8%AD%B0%E5%AE%A4",
    );
  });
});
