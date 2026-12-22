import type { Page, TestInfo } from "@playwright/test";
import { evidence, usedValue } from "../helpers/evidence";
import { existingPurposeFor, purposeFor, slotFor, toDatetimeLocal } from "../helpers/reservations";
import {
  cancelReservationAs,
  createReservationAs,
  decideAsAdmin,
  findActiveResource,
  findOrCreateInactiveResource,
  type Resource,
} from "../helpers/setup-data";
import { test, expect } from "../helpers/workflow-test";

/**
 * 予約申請フォーム（/reservations/new）の結合テスト。
 * 元にした試験ケース：Docs/test/reservations-new/cases.md
 */

const MINUTE = 60_000;
const DAY = 24 * 60 * MINUTE;
const DUPLICATE_MESSAGE = "指定した時間帯は既に予約が入っています";
const LIMIT_MESSAGE =
  "一括で登録できるのは 20 件までです。指定された終了日では 20 件を超えるため、登録できません。終了日を見直してください。";

const addMinutes = (d: Date, n: number) => new Date(d.getTime() + n * MINUTE);
const addDays = (d: Date, n: number) => new Date(d.getTime() + n * DAY);
/** 同じ日の n か月後（日が 28 日以下のときだけ使う）。 */
const addMonths = (d: Date, n: number) => {
  const r = new Date(d);
  r.setUTCMonth(r.getUTCMonth() + n);
  return r;
};
/** 画面（マイ予約一覧）と同じ形式の日時。 */
const shown = (d: Date) => d.toLocaleString("ja-JP", { timeZone: "UTC" });

/** RSV-NEW-D-01：有効で、承認が不要なリソース */
const resourceD01 = () =>
  findActiveResource((r) => !r.requiresApproval, "承認が不要な有効なリソース");
/** RSV-NEW-D-02：有効で、承認が必要なリソース */
const resourceD02 = () =>
  findActiveResource((r) => r.requiresApproval, "承認が必要な有効なリソース");
/** RSV-NEW-D-04：D-01 とは別の、有効で、承認が不要なリソース */
const resourceD04 = (d01: Resource) =>
  findActiveResource(
    (r) => !r.requiresApproval && r.id !== d01.id,
    "D-01 とは別の、承認が不要な有効なリソース",
  );

/** 予約申請フォームを開き、入力を受け付けられるようになるまで待つ。 */
async function openForm(page: Page) {
  await page.goto("/reservations/new");
  await page.waitForLoadState("networkidle", { timeout: 10_000 }).catch(() => undefined);
}

/**
 * 画面を縦に広げる。選択肢の一覧は、画面の大きさが変わると閉じる。ページ全体を撮るときに
 * 大きさが変わらないように、開く前にページ全体が収まる大きさにしておく。
 */
const fitWholePage = (page: Page) => page.setViewportSize({ width: 1280, height: 1400 });

/** 選択欄を開く。画面の準備が整う前のクリックは効かないことがあるので、開かなければ押し直す。 */
async function openSelect(page: Page, name: string) {
  const options = page.getByRole("option");
  for (let i = 0; i < 4; i++) {
    await page.getByRole("combobox", { name }).click();
    const opened = await options
      .first()
      .waitFor({ timeout: 2_000 })
      .then(() => true)
      .catch(() => false);
    if (opened) return;
  }
}

async function chooseRepeat(page: Page, type: "繰り返さない" | "毎週" | "毎月") {
  await openSelect(page, "繰り返し");
  await page.getByRole("option", { name: type }).click();
  await usedValue("繰り返し", type);
}

type Input = {
  /** null は、選ばない（空欄） */
  resource: { id: string; data: Resource } | null;
  start: Date | null;
  end: Date | null;
  purpose: string | null;
  /** 省略すると基本の入力（2） */
  attendees?: number | null;
  repeat?: "毎週" | "毎月";
  /** 繰り返しの終了日（日付だけを使う）。null は空欄 */
  until?: Date | null;
};

/** フォームに入力し、入れた値をエビデンスに残す。 */
async function fillForm(page: Page, input: Input) {
  const attendees = input.attendees === undefined ? 2 : input.attendees;
  if (input.resource) {
    await usedValue(`リソース（${input.resource.id}）`, input.resource.data.name);
    await openSelect(page, "リソース *");
    await page.getByRole("option", { name: input.resource.data.name }).click();
  } else {
    await usedValue("リソース", null);
  }
  await usedValue("開始日時", input.start);
  if (input.start) await page.getByLabel("開始日時 *").fill(toDatetimeLocal(input.start));
  await usedValue("終了日時", input.end);
  if (input.end) await page.getByLabel("終了日時 *").fill(toDatetimeLocal(input.end));
  await usedValue("利用目的", input.purpose);
  if (input.purpose) await page.getByLabel("利用目的 *").fill(input.purpose);
  await usedValue("参加人数", attendees);
  if (attendees !== null) await page.getByLabel("参加人数").fill(String(attendees));
  if (input.repeat) {
    await chooseRepeat(page, input.repeat);
    await fillUntil(page, input.until ?? null);
  }
}

async function fillUntil(page: Page, until: Date | null) {
  // 日付だけの欄なので、時刻を付けずに残す
  await usedValue(
    "繰り返しの終了日",
    until ? until.toLocaleDateString("ja-JP", { timeZone: "UTC" }) : null,
  );
  if (until) {
    await page.getByLabel("繰り返しの終了日 *").fill(toDatetimeLocal(until).slice(0, 10));
  }
}

/** 「予約を申請する」を押し、結果（画面の移動、メッセージ、入力のエラー）が出るまで待つ。 */
async function submit(page: Page) {
  await page.getByRole("button", { name: "予約を申請する" }).click();
  await page
    .getByRole("heading", { name: "マイ予約", level: 1 })
    .or(page.getByText(DUPLICATE_MESSAGE))
    .or(page.getByText(LIMIT_MESSAGE))
    .or(page.getByText(/必須です|有効なリソース|入力してください|より後に|以降の日付/))
    .first()
    .waitFor({ timeout: 10_000 })
    .catch(() => undefined);
}

/** マイ予約一覧を開き直す。 */
async function openList(page: Page) {
  await page.goto("/reservations");
  await page.getByRole("heading", { name: "マイ予約", level: 1 }).waitFor({ timeout: 10_000 });
}

const rowsWith = (page: Page, text: string) => page.getByRole("row").filter({ hasText: text });
const rowsAt = (page: Page, text: string, start: Date, end: Date) =>
  rowsWith(page, text)
    .filter({ hasText: shown(start) })
    .filter({ hasText: shown(end) });

/** 前提の予約を API で作り、使った値をエビデンスに残す。 */
async function existing(
  testInfo: TestInfo,
  dataId: string,
  resource: Resource,
  start: Date,
  end: Date,
  status: "承認済み" | "承認待ち" | "却下" | "キャンセル済み",
) {
  const purpose = existingPurposeFor(testInfo);
  const r = await createReservationAs("member", { resourceId: resource.id, start, end, purpose });
  if (status === "却下") await decideAsAdmin(r.id, "reject");
  if (status === "キャンセル済み") await cancelReservationAs("member", r.id);
  await usedValue(`既存の予約（${dataId}）のリソース`, resource.name);
  await usedValue("既存の予約の開始日時", start);
  await usedValue("既存の予約の終了日時", end);
  await usedValue("既存の予約の状態", status);
  await usedValue("既存の予約の利用目的", purpose);
}

/** 月末のケースの開始日時：枠の開始の日以降で最初に来る 1 月 31 日の、枠の開始と同じ時刻。 */
function nextJanuary31(from: Date): Date {
  let d = from;
  while (!(d.getUTCMonth() === 0 && d.getUTCDate() === 31)) d = addDays(d, 1);
  return d;
}

test.describe("画面アクセス・認可", () => {
  test("RSV-NEW-TC-001 MEMBER でサインインして開くと、予約申請フォームが表示される", async ({
    page,
  }) => {
    await usedValue("ロール", "一般社員（MEMBER）");
    await openForm(page);
    await evidence(page, "予約申請フォーム");
    await expect
      .soft(
        page.getByRole("heading", { name: "予約申請", level: 1 }),
        "予約申請フォームの見出しが表示されている",
      )
      .toBeVisible();
    await expect(
      page.getByRole("button", { name: "予約を申請する" }),
      "予約申請フォームの申請のボタンが表示されている",
    ).toBeVisible();
  });

  test.describe("承認者", () => {
    test.use({ storageState: "playwright/.auth/approver.json" });
    test("RSV-NEW-TC-002 APPROVER でサインインして開くと、予約申請フォームが表示される", async ({
      page,
    }) => {
      await usedValue("ロール", "承認者（APPROVER）");
      await openForm(page);
      await evidence(page, "予約申請フォーム");
      await expect
        .soft(
          page.getByRole("heading", { name: "予約申請", level: 1 }),
          "予約申請フォームの見出しが表示されている",
        )
        .toBeVisible();
      await expect(
        page.getByRole("button", { name: "予約を申請する" }),
        "予約申請フォームの申請のボタンが表示されている",
      ).toBeVisible();
    });
  });

  test.describe("管理者", () => {
    test.use({ storageState: "playwright/.auth/admin.json" });
    test("RSV-NEW-TC-003 ADMIN でサインインして開くと、予約申請フォームが表示される", async ({
      page,
    }) => {
      await usedValue("ロール", "管理者（ADMIN）");
      await openForm(page);
      await evidence(page, "予約申請フォーム");
      await expect
        .soft(
          page.getByRole("heading", { name: "予約申請", level: 1 }),
          "予約申請フォームの見出しが表示されている",
        )
        .toBeVisible();
      await expect(
        page.getByRole("button", { name: "予約を申請する" }),
        "予約申請フォームの申請のボタンが表示されている",
      ).toBeVisible();
    });
  });
});

test.describe("初期表示", () => {
  test("RSV-NEW-TC-004 開いた直後は「繰り返さない」が選ばれ、繰り返しの終了日の欄が表示されない", async ({
    page,
  }) => {
    await usedValue("ロール", "一般社員（MEMBER）");
    await openForm(page);
    await evidence(page, "予約申請フォームの繰り返しの欄");
    await expect
      .soft(
        page.getByRole("combobox", { name: "繰り返し" }),
        "繰り返しに「繰り返さない」が選ばれている",
      )
      .toHaveText("繰り返さない");
    await expect(
      page.getByLabel("繰り返しの終了日"),
      "繰り返しの終了日の入力欄が表示されていない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-005 MEMBER の選択肢に、有効なリソースが含まれ、無効なリソースが含まれない", async ({
    page,
  }) => {
    const d01 = await resourceD01();
    const d03 = await findOrCreateInactiveResource();
    await usedValue("有効なリソース（RSV-NEW-D-01）", d01.name);
    await usedValue("無効なリソース（RSV-NEW-D-03）", d03.name);
    await fitWholePage(page);
    await openForm(page);
    await openSelect(page, "リソース *");
    await evidence(page, "リソース選択の選択肢");
    await expect
      .soft(
        page.getByRole("option", { name: d01.name }),
        "リソース選択の選択肢に、有効なリソースが1件含まれている",
      )
      .toHaveCount(1);
    await expect(
      page.getByRole("option", { name: d03.name }),
      "リソース選択の選択肢に、無効なリソースが含まれていない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-006 リソース詳細から開くと、そのリソースが初期値として選ばれている", async ({
    page,
  }) => {
    const d01 = await resourceD01();
    await usedValue("リソース（RSV-NEW-D-01）", d01.name);
    await page.goto(`/resources/${d01.id}`);
    await page.getByRole("link", { name: "このリソースを予約する" }).click();
    await page
      .getByRole("heading", { name: "予約申請", level: 1 })
      .waitFor({ timeout: 10_000 })
      .catch(() => undefined);
    await evidence(page, "予約申請フォームのリソース選択欄");
    await expect(
      page.getByRole("combobox", { name: "リソース *" }),
      "リソース選択欄に、遷移元のリソースの名前が選ばれている",
    ).toContainText(d01.name);
  });

  test.describe("管理者", () => {
    test.use({ storageState: "playwright/.auth/admin.json" });
    test("RSV-NEW-TC-007 ADMIN の選択肢に、無効なリソースが含まれない", async ({ page }) => {
      const d01 = await resourceD01();
      const d03 = await findOrCreateInactiveResource();
      await usedValue("有効なリソース（RSV-NEW-D-01）", d01.name);
      await usedValue("無効なリソース（RSV-NEW-D-03）", d03.name);
      await fitWholePage(page);
      await openForm(page);
      await openSelect(page, "リソース *");
      await evidence(page, "リソース選択の選択肢");
      await expect(
        page.getByRole("option", { name: d01.name }),
        "選択肢が開いていて、有効なリソースが1件出ている",
      ).toHaveCount(1);
      await expect(
        page.getByRole("option", { name: d03.name }),
        "リソース選択の選択肢に、無効なリソースが含まれていない",
      ).toHaveCount(0);
    });
  });
});

test.describe("リソース選択", () => {
  test("RSV-NEW-TC-008 リソースを選ばずに申請すると、申請できない", async ({ page }, testInfo) => {
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, { resource: null, start, end, purpose });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });
});

test.describe("開始日時・終了日時", () => {
  test("RSV-NEW-TC-009 開始日時を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: null,
      end,
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-010 終了日時を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: null,
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-011 終了日時を開始日時より前にすると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: addMinutes(start, 30),
      end: start,
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-012 終了日時を開始日時と同じにすると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: start,
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-013 終了日時を開始日時より後にすると、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });
});

test.describe("利用目的", () => {
  test("RSV-NEW-TC-014 利用目的を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose: null,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, d01.name, start, end),
      "マイ予約一覧に、このテストで選んだリソースと日時の予約がない",
    ).toHaveCount(0);
  });
});

test.describe("参加人数", () => {
  test("RSV-NEW-TC-015 参加人数を入力せずに申請しても、申請できる", async ({ page }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      attendees: null,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });
});

test.describe("繰り返しの設定", () => {
  test("RSV-NEW-TC-016 「毎週」を選ぶと、繰り返しの終了日の欄が表示される", async ({ page }) => {
    await openForm(page);
    await chooseRepeat(page, "毎週");
    await evidence(page, "予約申請フォームの繰り返しの欄");
    await expect(
      page.getByLabel("繰り返しの終了日"),
      "繰り返しの終了日の入力欄が表示されている",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-017 「毎月」を選ぶと、繰り返しの終了日の欄が表示される", async ({ page }) => {
    await openForm(page);
    await chooseRepeat(page, "毎月");
    await evidence(page, "予約申請フォームの繰り返しの欄");
    await expect(
      page.getByLabel("繰り返しの終了日"),
      "繰り返しの終了日の入力欄が表示されている",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-018 「毎週」から「繰り返さない」に戻すと、繰り返しの終了日の欄が表示されなくなる", async ({
    page,
  }) => {
    await openForm(page);
    await chooseRepeat(page, "毎週");
    await evidence(page, "「毎週」を選んだ直後の繰り返しの欄");
    await expect(
      page.getByLabel("繰り返しの終了日"),
      "戻す前は、繰り返しの終了日の入力欄が表示されている",
    ).toBeVisible();
    await chooseRepeat(page, "繰り返さない");
    await evidence(page, "予約申請フォームの繰り返しの欄");
    await expect(
      page.getByLabel("繰り返しの終了日"),
      "繰り返しの終了日の入力欄が表示されていない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-019 「毎週」で終了日を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: null,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-020 「毎月」で終了日を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎月",
      until: null,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-021 繰り返しの終了日が開始日の前日だと、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, -1),
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-022 繰り返しの終了日が開始日と同じ日だと、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: start,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-023 繰り返しの終了日が開始日の翌日だと、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 1),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });
});

test.describe("繰り返しで作られる予約", () => {
  test("RSV-NEW-TC-024 「毎週」で申請すると、1週間ごとに終了日までの予約が作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(rowsAt(page, purpose, start, end), "マイ予約一覧に、枠の開始の日の予約が1件ある")
      .toHaveCount(1);
    await expect
      .soft(
        rowsAt(page, purpose, addDays(start, 7), addDays(end, 7)),
        "マイ予約一覧に、1週間後の同じ時刻の予約が1件ある",
      )
      .toHaveCount(1);
    await expect
      .soft(
        rowsAt(page, purpose, addDays(start, 14), addDays(end, 14)),
        "マイ予約一覧に、2週間後の同じ時刻の予約が1件ある",
      )
      .toHaveCount(1);
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約が3件ある",
    ).toHaveCount(3);
  });

  test("RSV-NEW-TC-025 「毎月」で申請すると、1か月ごとに終了日までの予約が作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const slot = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    // 枠の開始の日以降で最初に来る、1日から28日までの日
    let start = slot.start;
    while (start.getUTCDate() > 28) start = addDays(start, 1);
    const end = addMinutes(start, 60);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎月",
      until: addDays(addMonths(start, 2), 3),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(rowsAt(page, purpose, start, end), "マイ予約一覧に、開始日の予約が1件ある")
      .toHaveCount(1);
    await expect
      .soft(
        rowsAt(page, purpose, addMonths(start, 1), addMinutes(addMonths(start, 1), 60)),
        "マイ予約一覧に、1か月後の同じ日、同じ時刻の予約が1件ある",
      )
      .toHaveCount(1);
    await expect
      .soft(
        rowsAt(page, purpose, addMonths(start, 2), addMinutes(addMonths(start, 2), 60)),
        "マイ予約一覧に、2か月後の同じ日、同じ時刻の予約が1件ある",
      )
      .toHaveCount(1);
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約が3件ある",
    ).toHaveCount(3);
  });

  test("RSV-NEW-TC-026 「毎月」で31日から始めると、2月の予約は末日に作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    const janStart = nextJanuary31(start);
    const janEnd = addMinutes(janStart, 60);
    const year = janStart.getUTCFullYear();
    // 時刻は枠の開始と同じにする
    const timeOfDay = janStart.getTime() - Date.UTC(year, 0, 31);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: janStart,
      end: janEnd,
      purpose,
      repeat: "毎月",
      until: new Date(Date.UTC(year, 2, 31)),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    // 3月の0日＝2月の末日
    const february = new Date(Date.UTC(year, 2, 0) + timeOfDay);
    await expect(
      rowsAt(page, purpose, february, addMinutes(february, 60)),
      "マイ予約一覧に、2月の末日の、同じ時刻の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-027 「毎月」で31日から始めると、3月の予約は31日に作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    const janStart = nextJanuary31(start);
    const janEnd = addMinutes(janStart, 60);
    const year = janStart.getUTCFullYear();
    // 時刻は枠の開始と同じにする
    const timeOfDay = janStart.getTime() - Date.UTC(year, 0, 31);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: janStart,
      end: janEnd,
      purpose,
      repeat: "毎月",
      until: new Date(Date.UTC(year, 2, 31)),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    const march = new Date(Date.UTC(year, 2, 31) + timeOfDay);
    await expect(
      rowsAt(page, purpose, march, addMinutes(march, 60)),
      "マイ予約一覧に、3月31日の、同じ時刻の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-028 終了日の当日に開始する予約も作られる", async ({ page }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 7),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(
        rowsAt(page, purpose, addDays(start, 7), addDays(end, 7)),
        "マイ予約一覧に、終了日の当日の予約が1件ある",
      )
      .toHaveCount(1);
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約が2件ある",
    ).toHaveCount(2);
  });

  test("RSV-NEW-TC-029 終了日より後に開始する予約は作られない", async ({ page }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 6),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(
        rowsAt(page, purpose, addDays(start, 7), addDays(end, 7)),
        "マイ予約一覧に、1週間後（終了日の翌日）の予約がない",
      )
      .toHaveCount(0);
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-030 2件目以降の終了日時は、開始日時に元の所要時間を足した時刻になる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(
        rowsAt(page, purpose, addDays(start, 7), addMinutes(addDays(start, 7), 60)),
        "マイ予約一覧の2件目の終了日時が、開始日時の1時間後になっている",
      )
      .toHaveCount(1);
    await expect(
      rowsAt(page, purpose, addDays(start, 14), addMinutes(addDays(start, 14), 60)),
      "マイ予約一覧の3件目の終了日時が、開始日時の1時間後になっている",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-031 終了日を入れてから「繰り返さない」に戻して申請すると、予約が1件だけ作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await chooseRepeat(page, "繰り返さない");
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(rowsAt(page, purpose, start, end), "マイ予約一覧に、枠の開始の日の予約が1件ある")
      .toHaveCount(1);
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-032 ちょうど20件になる設定で申請すると、20件の予約が作られる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 133),
    });
    await submit(page);
    await openList(page);
    let found = await rowsWith(page, purpose).count();
    await evidence(page, "マイ予約一覧（1ページ目）");
    const next = page.getByRole("link", { name: "次へ" });
    if (await next.isVisible()) {
      await next.click();
      await page.getByText(/^2 \/ \d+ ページ/).waitFor({ timeout: 10_000 });
      found += await rowsWith(page, purpose).count();
      await evidence(page, "マイ予約一覧（2ページ目）");
    }
    expect(found, "マイ予約一覧の全ページを合わせて、このテストの利用目的の予約が20件ある").toBe(
      20,
    );
  });

  test("RSV-NEW-TC-033 21件になる設定で申請すると、上限のメッセージが表示され、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 140),
    });
    await submit(page);
    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(LIMIT_MESSAGE),
        "予約申請フォームに、20件までしか一括で登録できない旨の、仕様書どおりの文言が表示されている",
      )
      .toBeVisible();
    await expect(
      page.getByRole("heading", { name: "予約申請", level: 1 }),
      "予約申請フォームに留まっている（マイ予約一覧へ移っていない）",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-034 21件になる設定で申請して失敗したとき、予約が1件も作られない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 140),
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    let found = await rowsWith(page, purpose).count();
    await evidence(page, "マイ予約一覧（1ページ目）");
    const next = page.getByRole("link", { name: "次へ" });
    if (await next.isVisible()) {
      await next.click();
      await page.getByText(/^2 \/ \d+ ページ/).waitFor({ timeout: 10_000 });
      found += await rowsWith(page, purpose).count();
      await evidence(page, "マイ予約一覧（2ページ目）");
    }
    expect(found, "マイ予約一覧の全ページを合わせて、このテストの利用目的の予約が1件もない").toBe(
      0,
    );
  });
});

test.describe("既存の予約との重複", () => {
  test("RSV-NEW-TC-035 承認済みの予約と同じ時間帯で申請すると、重複のメッセージが表示され、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, end, "承認済み");
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(DUPLICATE_MESSAGE),
        "予約申請フォームに「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-036 承認待ちの予約と同じ時間帯で申請すると、重複のメッセージが表示され、申請できない", async ({
    page,
  }, testInfo) => {
    const d02 = await resourceD02();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-02", d02, start, end, "承認待ち");
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-02", data: d02 }, start, end, purpose });
    await submit(page);
    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(DUPLICATE_MESSAGE),
        "予約申請フォームに「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-037 既存の予約の内側に収まる時間帯で申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, end, "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: addMinutes(start, 15),
      end: addMinutes(start, 45),
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-038 既存の予約を含む長い時間帯で申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(
      testInfo,
      "RSV-NEW-D-01",
      d01,
      addMinutes(start, 15),
      addMinutes(start, 45),
      "承認済み",
    );
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-039 既存の予約の開始側に一部重なると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, addMinutes(start, 30), end, "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: addMinutes(start, 45),
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-040 既存の予約の終了側に一部重なると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, addMinutes(start, 30), "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: addMinutes(start, 15),
      end,
      purpose,
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-041 申請の終了が既存の予約の開始と同じとき、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, addMinutes(start, 30), end, "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: addMinutes(start, 30),
      purpose,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, addMinutes(start, 30)),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-042 申請の開始が既存の予約の終了と同じとき、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, addMinutes(start, 30), "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: addMinutes(start, 30),
      end,
      purpose,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, addMinutes(start, 30), end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-043 既存の予約より前の離れた時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, addMinutes(start, 45), end, "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: addMinutes(start, 30),
      purpose,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, addMinutes(start, 30)),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-044 既存の予約より後の離れた時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, addMinutes(start, 15), "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start: addMinutes(start, 30),
      end,
      purpose,
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, addMinutes(start, 30), end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-045 却下された予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const d02 = await resourceD02();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-02", d02, start, end, "却下");
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-02", data: d02 }, start, end, purpose });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-046 キャンセル済みの予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, start, end, "キャンセル済み");
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-047 別のリソースの予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const d04 = await resourceD04(d01);
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-04", d04, start, end, "承認済み");
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsAt(page, purpose, start, end),
      "マイ予約一覧に、このテストの利用目的と日時の予約が1件ある",
    ).toHaveCount(1);
  });
});

test.describe("繰り返しでの重複", () => {
  test("RSV-NEW-TC-048 繰り返しの2件目が既存の予約と重なると、重複のメッセージが表示され、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, addDays(start, 7), addDays(end, 7), "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(DUPLICATE_MESSAGE),
        "予約申請フォームに「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-049 繰り返しの2件目が重なって失敗したとき、重ならない回も含めて1件も作られない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await existing(testInfo, "RSV-NEW-D-01", d01, addDays(start, 7), addDays(end, 7), "承認済み");
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-050 所要時間が1週間より長く、繰り返しの予約どうしが重なると、申請できない", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end: addDays(end, 7),
      purpose,
      repeat: "毎週",
      until: addDays(start, 7),
    });
    await submit(page);
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });
});

test.describe("申請後の結果と画面遷移", () => {
  test("RSV-NEW-TC-051 承認が不要なリソースで申請すると、マイ予約一覧へ移り、承認済みと表示される", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-01", data: d01 }, start, end, purpose });
    await submit(page);
    await evidence(page, "マイ予約一覧のステータスバッジ");
    await expect
      .soft(page, "申請のあと、マイ予約一覧へ移っている")
      .toHaveURL(/\/reservations(\?.*)?$/);
    await expect(
      rowsAt(page, purpose, start, end).getByText("承認済み", { exact: true }),
      "作った予約の行に「承認済み」と表示されている",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-052 承認が必要なリソースで申請すると、マイ予約一覧へ移り、承認待ちと表示される", async ({
    page,
  }, testInfo) => {
    const d02 = await resourceD02();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, { resource: { id: "RSV-NEW-D-02", data: d02 }, start, end, purpose });
    await submit(page);
    await evidence(page, "マイ予約一覧のステータスバッジ");
    await expect
      .soft(page, "申請のあと、マイ予約一覧へ移っている")
      .toHaveURL(/\/reservations(\?.*)?$/);
    await expect(
      rowsAt(page, purpose, start, end).getByText("承認待ち", { exact: true }),
      "作った予約の行に「承認待ち」と表示されている",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-053 繰り返しの申請に成功すると、マイ予約一覧へ移り、作成した件数のメッセージが表示される", async ({
    page,
  }, testInfo) => {
    const d01 = await resourceD01();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-01", data: d01 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await evidence(page, "マイ予約一覧のメッセージ");
    await expect
      .soft(
        page.getByText("3 件の予約を作成しました", { exact: true }),
        "「3 件の予約を作成しました」が表示されている",
      )
      .toBeVisible();
    await expect(page, "申請のあと、マイ予約一覧へ移っている").toHaveURL(/\/reservations(\?.*)?$/);
  });

  test("RSV-NEW-TC-054 承認が必要なリソースで繰り返すと、作られた3件がすべて承認待ちと表示される", async ({
    page,
  }, testInfo) => {
    const d02 = await resourceD02();
    const { start, end } = slotFor(testInfo);
    const purpose = purposeFor(testInfo);
    await openForm(page);
    await fillForm(page, {
      resource: { id: "RSV-NEW-D-02", data: d02 },
      start,
      end,
      purpose,
      repeat: "毎週",
      until: addDays(start, 16),
    });
    await submit(page);
    await openList(page);
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(rowsWith(page, purpose), "マイ予約一覧に、このテストの利用目的の予約が3件ある")
      .toHaveCount(3);
    await expect(
      rowsWith(page, purpose).getByText("承認待ち", { exact: true }),
      "作られた3件の行に「承認待ち」と表示されている",
    ).toHaveCount(3);
  });
});
