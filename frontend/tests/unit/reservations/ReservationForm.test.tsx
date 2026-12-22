/**
 * ReservationForm（予約申請フォーム）のコンポーネントテスト。
 * 繰り返し予約の入力欄、検証、送信内容、成功後のメッセージ、エラー表示を検証する。
 */
import { describe, it, expect, vi, beforeAll, beforeEach } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ResourceResponse } from "@/lib/types/api";

const pushMock = vi.fn();
const backMock = vi.fn();
const createReservationActionMock = vi.fn();
const toastSuccessMock = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: pushMock, back: backMock }),
}));
vi.mock("sonner", () => ({
  toast: { success: (...args: unknown[]) => toastSuccessMock(...args) },
}));
vi.mock("@/server/actions/reservations", () => ({
  createReservationAction: (...args: unknown[]) => createReservationActionMock(...args),
}));

const { ReservationForm } = await import("@/app/(authenticated)/reservations/new/ReservationForm");

const RESOURCE_ID = "20000000-0000-0000-0000-0000000000a1";
const RESOURCES: ResourceResponse[] = [
  {
    id: RESOURCE_ID,
    name: "第1会議室",
    category: "ROOM",
    capacity: 10,
    location: "3F",
    requiresApproval: false,
    isActive: true,
    description: null,
    createdAt: "2025-04-01T09:00:00",
  },
];

// Radix の Select を jsdom で開くために必要な API を補う
beforeAll(() => {
  window.HTMLElement.prototype.hasPointerCapture = vi.fn();
  window.HTMLElement.prototype.setPointerCapture = vi.fn();
  window.HTMLElement.prototype.releasePointerCapture = vi.fn();
  window.HTMLElement.prototype.scrollIntoView = vi.fn();
  globalThis.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  };
});

beforeEach(() => {
  pushMock.mockClear();
  backMock.mockClear();
  createReservationActionMock.mockReset();
  toastSuccessMock.mockClear();
});

/** リソース選択済みのフォームを描画する。 */
function renderForm() {
  return render(<ReservationForm resources={RESOURCES} defaultResourceId={RESOURCE_ID} />);
}

/** 開始・終了日時と利用目的を入力する（2025-07-01 10:00〜12:00）。 */
async function fillBasicFields(user: ReturnType<typeof userEvent.setup>) {
  fireEvent.change(screen.getByLabelText("開始日時 *"), { target: { value: "2025-07-01T10:00" } });
  fireEvent.change(screen.getByLabelText("終了日時 *"), { target: { value: "2025-07-01T12:00" } });
  await user.type(screen.getByLabelText("利用目的 *"), "定例会議");
}

/** 繰り返しの種類を選ぶ。 */
async function selectRecurrence(user: ReturnType<typeof userEvent.setup>, label: string) {
  await user.click(screen.getByTestId("reservation-recurrence-type-select"));
  await user.click(await screen.findByRole("option", { name: label }));
}

function setRecurrenceUntil(value: string) {
  fireEvent.change(screen.getByTestId("reservation-recurrence-until-input"), {
    target: { value },
  });
}

async function submit(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByRole("button", { name: "予約を申請する" }));
}

describe("ReservationForm: 繰り返しの入力欄", () => {
  it("デフォルトは「繰り返さない」で、終了日の入力欄は表示されない", () => {
    renderForm();

    expect(screen.getByTestId("reservation-recurrence-type-select")).toHaveTextContent(
      "繰り返さない",
    );
    expect(screen.queryByTestId("reservation-recurrence-until-input")).not.toBeInTheDocument();
  });

  it("「毎週」を選ぶと、終了日の入力欄が表示される", async () => {
    const user = userEvent.setup();
    renderForm();

    await selectRecurrence(user, "毎週");

    expect(screen.getByTestId("reservation-recurrence-until-input")).toBeInTheDocument();
  });

  it("「毎月」を選ぶと、終了日の入力欄が表示される", async () => {
    const user = userEvent.setup();
    renderForm();

    await selectRecurrence(user, "毎月");

    expect(screen.getByTestId("reservation-recurrence-until-input")).toBeInTheDocument();
  });

  it("「繰り返さない」に戻すと、終了日の入力欄が消える", async () => {
    const user = userEvent.setup();
    renderForm();
    await selectRecurrence(user, "毎週");
    expect(screen.getByTestId("reservation-recurrence-until-input")).toBeInTheDocument();

    await selectRecurrence(user, "繰り返さない");

    expect(screen.queryByTestId("reservation-recurrence-until-input")).not.toBeInTheDocument();
  });
});

describe("ReservationForm: 繰り返しの検証", () => {
  it("繰り返しで終了日が未入力なら、エラーを表示し、申請しない", async () => {
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");

    await submit(user);

    expect(await screen.findByText("繰り返しの終了日を入力してください")).toBeInTheDocument();
    expect(createReservationActionMock).not.toHaveBeenCalled();
  });

  it("終了日が開始日より前なら、エラーを表示し、申請しない", async () => {
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎月");
    setRecurrenceUntil("2025-06-30");

    await submit(user);

    expect(
      await screen.findByText("繰り返しの終了日は、開始日以降の日付を指定してください"),
    ).toBeInTheDocument();
    expect(createReservationActionMock).not.toHaveBeenCalled();
  });

  it("終了日が開始日と同じ日なら、検証を通る", async () => {
    createReservationActionMock.mockResolvedValue({ ok: true, data: [{ id: "x" }] });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");
    setRecurrenceUntil("2025-07-01");

    await submit(user);

    await waitFor(() => expect(createReservationActionMock).toHaveBeenCalledTimes(1));
  });
});

describe("ReservationForm: 送信内容", () => {
  it("毎週: recurrenceType と recurrenceUntil が Server Action に渡る", async () => {
    createReservationActionMock.mockResolvedValue({ ok: true, data: [{ id: "a" }, { id: "b" }] });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");
    setRecurrenceUntil("2025-07-08");

    await submit(user);

    await waitFor(() =>
      expect(createReservationActionMock).toHaveBeenCalledWith(
        expect.objectContaining({
          resourceId: RESOURCE_ID,
          startAt: "2025-07-01T10:00",
          endAt: "2025-07-01T12:00",
          recurrenceType: "WEEKLY",
          recurrenceUntil: "2025-07-08",
        }),
      ),
    );
  });

  it("毎月: recurrenceType が MONTHLY で渡る", async () => {
    createReservationActionMock.mockResolvedValue({ ok: true, data: [{ id: "a" }] });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎月");
    setRecurrenceUntil("2025-09-01");

    await submit(user);

    await waitFor(() =>
      expect(createReservationActionMock).toHaveBeenCalledWith(
        expect.objectContaining({ recurrenceType: "MONTHLY", recurrenceUntil: "2025-09-01" }),
      ),
    );
  });

  it("繰り返さない: recurrenceType は NONE で、終了日は渡らない（空文字）", async () => {
    createReservationActionMock.mockResolvedValue({ ok: true, data: { id: "single" } });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);

    await submit(user);

    await waitFor(() =>
      expect(createReservationActionMock).toHaveBeenCalledWith(
        expect.objectContaining({ recurrenceType: "NONE", recurrenceUntil: "" }),
      ),
    );
  });
});

describe("ReservationForm: 成功後", () => {
  it("繰り返し（配列の応答）: 「N 件の予約を作成しました」を表示して、一覧へ遷移する", async () => {
    createReservationActionMock.mockResolvedValue({
      ok: true,
      data: [{ id: "a" }, { id: "b" }, { id: "c" }],
    });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");
    setRecurrenceUntil("2025-07-15");

    await submit(user);

    await waitFor(() => expect(toastSuccessMock).toHaveBeenCalledWith("3 件の予約を作成しました"));
    expect(pushMock).toHaveBeenCalledWith("/reservations");
  });

  it("繰り返さない（単一の応答）: メッセージは出さず、従来どおり一覧へ遷移する", async () => {
    createReservationActionMock.mockResolvedValue({ ok: true, data: { id: "single" } });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);

    await submit(user);

    await waitFor(() => expect(pushMock).toHaveBeenCalledWith("/reservations"));
    expect(toastSuccessMock).not.toHaveBeenCalled();
  });
});

describe("ReservationForm: エラー表示", () => {
  it("重複（RESERVATION_CONFLICT）: 既存のメッセージを表示し、遷移しない", async () => {
    createReservationActionMock.mockResolvedValue({
      ok: false,
      code: "RESERVATION_CONFLICT",
      message: "重複予約があります",
    });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");
    setRecurrenceUntil("2025-07-22");

    await submit(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "指定した時間帯は既に予約が入っています。別の時間帯を選択してください。",
    );
    expect(pushMock).not.toHaveBeenCalled();
    expect(toastSuccessMock).not.toHaveBeenCalled();
  });

  it("20 件の上限超過（VALIDATION_ERROR）: サーバーのメッセージを表示し、遷移しない", async () => {
    const message =
      "一括で登録できるのは 20 件までです。指定された終了日では 20 件を超えるため、登録できません。終了日を見直してください。";
    createReservationActionMock.mockResolvedValue({ ok: false, code: "VALIDATION_ERROR", message });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);
    await selectRecurrence(user, "毎週");
    setRecurrenceUntil("2026-12-31");

    await submit(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(message);
    expect(pushMock).not.toHaveBeenCalled();
  });

  it("エラー表示の後に再送信すると、前のエラーは消える", async () => {
    createReservationActionMock
      .mockResolvedValueOnce({ ok: false, code: "RESERVATION_CONFLICT", message: "重複" })
      .mockResolvedValueOnce({ ok: true, data: { id: "single" } });
    const user = userEvent.setup();
    renderForm();
    await fillBasicFields(user);

    await submit(user);
    expect(await screen.findByRole("alert")).toBeInTheDocument();

    await submit(user);

    await waitFor(() => expect(pushMock).toHaveBeenCalledWith("/reservations"));
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
