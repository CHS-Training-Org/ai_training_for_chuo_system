import type { Page, TestInfo } from "@playwright/test";
import { test, expect } from "../helpers/workflow-test";
import { purposeFor, existingPurposeFor, slotFor, toDatetimeLocal } from "../helpers/reservations";
import {
  cancelReservationAs,
  createReservationAs,
  decideAsAdmin,
  findActiveResource,
  findOrCreateInactiveResource,
  type Resource,
} from "../helpers/setup-data";
import { evidence, usedValue } from "../helpers/evidence";

/**
 * 予約申請フォーム（/reservations/new）の結合テスト。
 * 元にした試験ケース：Docs/test/reservations-new/cases.md
 */

const MY_LIST_URL = /\/reservations(\?.*)?$/;
const CONFLICT_MESSAGE = "指定した時間帯は既に予約が入っています";

// ---- テストデータ（cases.md 1.2）----

/** RSV-NEW-D-01：有効で、承認が不要なリソース */
function d01(): Promise<Resource> {
  return findActiveResource((r) => !r.requiresApproval, "有効で、承認が不要なリソース");
}

/** RSV-NEW-D-02：有効で、承認が必要なリソース */
function d02(): Promise<Resource> {
  return findActiveResource((r) => r.requiresApproval, "有効で、承認が必要なリソース");
}

// ---- 操作の手順 ----

/** 割り当て枠の開始から minutes 分後の日時 */
function at(testInfo: TestInfo, minutes: number): Date {
  return new Date(slotFor(testInfo).start.getTime() + minutes * 60_000);
}

function escapeRegExp(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

/** リソース選択の選択肢（名前のあとに「（要承認）」などが付くので、先頭で一致させる） */
function option(page: Page, name: string) {
  return page.getByRole("option", { name: new RegExp(`^${escapeRegExp(name)}`) });
}

type FormInput = {
  resource: { label: string; value: Resource } | null;
  start: Date | null;
  end: Date | null;
  purpose: string | null;
  attendees: string | null;
};

/** 使った値を残してから、予約申請フォームに入力する。null の項目は空欄のままにする */
async function fillForm(page: Page, input: FormInput): Promise<void> {
  await usedValue(input.resource?.label ?? "リソース", input.resource?.value.name ?? null);
  await usedValue("開始日時", input.start);
  await usedValue("終了日時", input.end);
  await usedValue("利用目的", input.purpose);
  await usedValue("参加人数", input.attendees);

  if (input.resource) {
    await page.getByRole("combobox").click();
    await option(page, input.resource.value.name).click();
  }
  if (input.start) await page.getByLabel("開始日時 *").fill(toDatetimeLocal(input.start));
  if (input.end) await page.getByLabel("終了日時 *").fill(toDatetimeLocal(input.end));
  if (input.purpose !== null) await page.getByLabel("利用目的 *").fill(input.purpose);
  if (input.attendees !== null) await page.getByLabel("参加人数").fill(input.attendees);
}

/** 基本の入力（cases.md 1.3）。overrides で観点が対象にする項目だけを変える */
async function basicInput(
  testInfo: TestInfo,
  overrides: Partial<FormInput> = {},
): Promise<FormInput> {
  return {
    resource: { label: "リソース（RSV-NEW-D-01）", value: await d01() },
    start: at(testInfo, 0),
    end: at(testInfo, 30),
    purpose: purposeFor(testInfo),
    attendees: "2",
    ...overrides,
  };
}

/** 「予約を申請する」を押し、マイ予約一覧へ移るのを最大 waitMs ミリ秒待つ（移らなくても先へ進む） */
async function submit(page: Page, waitMs: number): Promise<void> {
  await page.getByRole("button", { name: "予約を申請する" }).click();
  await page.waitForURL(MY_LIST_URL, { timeout: waitMs }).catch(() => undefined);
}

/** 申請できないケース：押した直後のフォームを撮ってから、マイ予約一覧を開く */
async function submitExpectingRejection(page: Page): Promise<void> {
  await submit(page, 5_000);
  await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
  await page.goto("/reservations");
}

/** 申請できるケース：押して画面が移るのを待ち、マイ予約一覧を開く */
async function submitExpectingSuccess(page: Page): Promise<void> {
  await submit(page, 10_000);
  if (!MY_LIST_URL.test(page.url())) {
    await evidence(page, "「予約を申請する」を押した直後の予約申請フォーム");
  }
  await page.goto("/reservations");
}

/** 重複のケース：押してメッセージが出るのを待つ（出なくても先へ進む） */
async function submitExpectingConflict(page: Page): Promise<void> {
  await page.getByRole("button", { name: "予約を申請する" }).click();
  await page
    .getByText(CONFLICT_MESSAGE)
    .waitFor({ timeout: 10_000 })
    .catch(() => undefined);
}

/** マイ予約一覧で、利用目的がちょうど purpose の行 */
function rowsWith(page: Page, purpose: string) {
  return page
    .getByRole("row")
    .filter({ has: page.getByRole("cell", { name: purpose, exact: true }) });
}

// ---- 2.1 画面アクセス・認可 ----

test.describe("2.1 画面アクセス・認可", () => {
  test("RSV-NEW-TC-001 MEMBER でサインインして開くと、フォームが表示される", async ({ page }) => {
    await page.goto("/reservations/new");
    await evidence(page, "予約申請フォーム");
    await expect
      .soft(
        page.getByRole("heading", { name: "予約申請" }),
        "予約申請フォームの見出しが表示されている",
      )
      .toBeVisible();
    await expect(
      page.getByRole("button", { name: "予約を申請する" }),
      "予約申請フォームの申請ボタンが表示されている",
    ).toBeVisible();
  });

  test.describe("APPROVER", () => {
    test.use({ storageState: "playwright/.auth/approver.json" });

    test("RSV-NEW-TC-002 APPROVER でサインインして開くと、フォームが表示される", async ({
      page,
    }) => {
      await page.goto("/reservations/new");
      await evidence(page, "予約申請フォーム");
      await expect
        .soft(
          page.getByRole("heading", { name: "予約申請" }),
          "予約申請フォームの見出しが表示されている",
        )
        .toBeVisible();
      await expect(
        page.getByRole("button", { name: "予約を申請する" }),
        "予約申請フォームの申請ボタンが表示されている",
      ).toBeVisible();
    });
  });

  test.describe("ADMIN", () => {
    test.use({ storageState: "playwright/.auth/admin.json" });

    test("RSV-NEW-TC-003 ADMIN でサインインして開くと、フォームが表示される", async ({ page }) => {
      await page.goto("/reservations/new");
      await evidence(page, "予約申請フォーム");
      await expect
        .soft(
          page.getByRole("heading", { name: "予約申請" }),
          "予約申請フォームの見出しが表示されている",
        )
        .toBeVisible();
      await expect(
        page.getByRole("button", { name: "予約を申請する" }),
        "予約申請フォームの申請ボタンが表示されている",
      ).toBeVisible();
    });
  });
});

// ---- 2.2 初期表示 ----

test.describe("2.2 初期表示", () => {
  test("RSV-NEW-TC-004 リソース詳細の「このリソースを予約する」から開くと、そのリソースが選ばれている", async ({
    page,
  }) => {
    const resource = await d01();
    await usedValue("リソース（RSV-NEW-D-01）", resource.name);

    await page.goto(`/resources/${resource.id}`);
    await page.getByRole("link", { name: "このリソースを予約する" }).click();
    await expect(page, "予約申請フォームが開いた").toHaveURL(/\/reservations\/new/);

    await evidence(page, "リソース選択");
    await expect(
      page.getByRole("combobox"),
      "リソース選択欄で RSV-NEW-D-01 が選ばれている",
    ).toContainText(resource.name);
  });

  test("RSV-NEW-TC-005 MEMBER で開くと、選択肢に有効なリソースが含まれ、無効なリソースは含まれない", async ({
    page,
  }) => {
    const active = await d01();
    const inactive = await findOrCreateInactiveResource();
    await usedValue("有効なリソース（RSV-NEW-D-01）", active.name);
    await usedValue("無効なリソース（RSV-NEW-D-03）", inactive.name);

    await page.goto("/reservations/new");
    await page.getByRole("combobox").click();

    await evidence(page, "リソース選択の選択肢");
    await expect
      .soft(
        option(page, active.name),
        "リソース選択の選択肢に、有効なリソース（RSV-NEW-D-01）がある",
      )
      .toHaveCount(1);
    await expect(
      option(page, inactive.name),
      "リソース選択の選択肢に、無効なリソース（RSV-NEW-D-03）がない",
    ).toHaveCount(0);
  });
});

// ---- 2.3 リソース選択 ----

test.describe("2.3 リソース選択", () => {
  test("RSV-NEW-TC-006 リソースを選ばずに申請すると、申請できない", async ({ page }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { resource: null }));
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });
});

// ---- 2.4 開始日時・終了日時 ----

test.describe("2.4 開始日時・終了日時", () => {
  test("RSV-NEW-TC-007 開始日時を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { start: null }));
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-008 終了日時を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { end: null }));
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });
});

// ---- 2.5 利用目的 ----

test.describe("2.5 利用目的", () => {
  test("RSV-NEW-TC-009 利用目的を入力せずに申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const input = await basicInput(testInfo, { purpose: null });
    const resourceName = input.resource!.value.name;
    // 利用目的が空欄なので、申請の前後で、マイ予約一覧のこのリソースの行の数を比べる
    await page.goto("/reservations");
    const before = await page.getByRole("row").filter({ hasText: resourceName }).count();
    await usedValue("申請前のマイ予約一覧の、このリソースの予約の件数", before);

    await page.goto("/reservations/new");
    await fillForm(page, input);
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      page.getByRole("row").filter({ hasText: resourceName }),
      "マイ予約一覧の、このリソースの予約の件数が申請前から増えていない",
    ).toHaveCount(before);
  });

  test("RSV-NEW-TC-010 利用目的を 255 文字入力して申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const purpose = purposeFor(testInfo).padEnd(255, "a");
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { purpose }));
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purpose),
      "マイ予約一覧に、このテストの利用目的（255文字）の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-011 利用目的を 256 文字入力して申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    const purpose = purposeFor(testInfo).padEnd(256, "a");
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { purpose }));
    await submitExpectingRejection(page);

    // 255文字で切り詰めて登録された場合も見つけられるよう、先頭の255文字でも探す
    await evidence(page, "マイ予約一覧");
    await expect
      .soft(rowsWith(page, purpose), "マイ予約一覧に、このテストの利用目的（256文字）の予約がない")
      .toHaveCount(0);
    await expect(
      rowsWith(page, purpose.slice(0, 255)),
      "マイ予約一覧に、このテストの利用目的の先頭255文字の予約がない",
    ).toHaveCount(0);
  });
});

// ---- 2.6 参加人数 ----

test.describe("2.6 参加人数", () => {
  test("RSV-NEW-TC-012 参加人数を空欄のまま申請すると、申請できる", async ({ page }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { attendees: null }));
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-013 参加人数に 1 を入力して申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { attendees: "1" }));
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-014 参加人数に 0 を入力して申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo, { attendees: "0" }));
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });
});

// ---- 2.7 項目間の相関（開始日時と終了日時）----

test.describe("2.7 項目間の相関（開始日時と終了日時）", () => {
  test("RSV-NEW-TC-015 終了日時に開始日時より前の日時を入れて申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, { start: at(testInfo, 30), end: at(testInfo, 29) }),
    );
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-016 終了日時に開始日時と同じ日時を入れて申請すると、申請できない", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, { start: at(testInfo, 30), end: at(testInfo, 30) }),
    );
    await submitExpectingRejection(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-017 終了日時に開始日時の1分後を入れて申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, { start: at(testInfo, 0), end: at(testInfo, 1) }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });
});

// ---- 2.8 重複予約 ----

/** 既存予約を API で作り、使った値を残す。状態は画面の表示で残す */
async function existing(
  testInfo: TestInfo,
  label: string,
  resource: Resource,
  startMin: number,
  endMin: number,
  statusLabel: string,
) {
  const start = at(testInfo, startMin);
  const end = at(testInfo, endMin);
  const purpose = existingPurposeFor(testInfo);
  const created = await createReservationAs("member", {
    resourceId: resource.id,
    start,
    end,
    purpose,
  });
  await usedValue(`既存予約（${label}）のリソース`, resource.name);
  await usedValue(`既存予約（${label}）の開始日時`, start);
  await usedValue(`既存予約（${label}）の終了日時`, end);
  await usedValue(`既存予約（${label}）の利用目的`, purpose);
  await usedValue(`既存予約（${label}）の状態`, statusLabel);
  return created;
}

test.describe("2.8 重複予約", () => {
  test("RSV-NEW-TC-018 承認待ちの予約より完全に前の時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 0),
        end: at(testInfo, 10),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-019 新しい予約の終了日時が承認待ちの予約の開始日時と同じとき、申請できる", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 0),
        end: at(testInfo, 20),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-020 新しい予約の開始日時が承認待ちの予約の終了日時と同じとき、申請できる", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 40),
        end: at(testInfo, 60),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-021 承認待ちの予約より完全に後の時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 50),
        end: at(testInfo, 60),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-022 承認待ちの予約の前半と一部重なる時間帯で申請すると、メッセージが表示され申請できない", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 10),
        end: at(testInfo, 30),
      }),
    );
    await submitExpectingConflict(page);

    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(CONFLICT_MESSAGE),
        "予約申請フォームのメッセージ欄に「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await page.goto("/reservations");
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-023 承認待ちの予約の後半と一部重なる時間帯で申請すると、メッセージが表示され申請できない", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 30),
        end: at(testInfo, 50),
      }),
    );
    await submitExpectingConflict(page);

    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(CONFLICT_MESSAGE),
        "予約申請フォームのメッセージ欄に「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await page.goto("/reservations");
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-024 承認待ちの予約をすべて含む時間帯で申請すると、メッセージが表示され申請できない", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 10),
        end: at(testInfo, 50),
      }),
    );
    await submitExpectingConflict(page);

    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(CONFLICT_MESSAGE),
        "予約申請フォームのメッセージ欄に「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await page.goto("/reservations");
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-025 承認待ちの予約の内側に収まる時間帯で申請すると、メッセージが表示され申請できない", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "承認待ち");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 25),
        end: at(testInfo, 35),
      }),
    );
    await submitExpectingConflict(page);

    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(CONFLICT_MESSAGE),
        "予約申請フォームのメッセージ欄に「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await page.goto("/reservations");
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-026 承認済みの予約と同じ時間帯で申請すると、メッセージが表示され申請できない", async ({
    page,
  }, testInfo) => {
    const resource = await d01();
    await existing(testInfo, "RSV-NEW-D-01", resource, 20, 40, "承認済み");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-01）", value: resource },
        start: at(testInfo, 20),
        end: at(testInfo, 40),
      }),
    );
    await submitExpectingConflict(page);

    await evidence(page, "予約申請フォームのメッセージ欄");
    await expect
      .soft(
        page.getByText(CONFLICT_MESSAGE),
        "予約申請フォームのメッセージ欄に「指定した時間帯は既に予約が入っています」が表示されている",
      )
      .toBeVisible();
    await page.goto("/reservations");
    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約がない",
    ).toHaveCount(0);
  });

  test("RSV-NEW-TC-027 却下された予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    // 却下された予約は承認が必要なリソースにしか生まれないため、RSV-NEW-D-02 で用意する（code.md 3章）
    const resource = await d02();
    const created = await existing(testInfo, "RSV-NEW-D-02", resource, 20, 40, "却下");
    await decideAsAdmin(created.id, "reject");

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
        start: at(testInfo, 20),
        end: at(testInfo, 40),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-028 キャンセル済みの予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const resource = await d01();
    const created = await existing(testInfo, "RSV-NEW-D-01", resource, 20, 40, "キャンセル済み");
    await cancelReservationAs("member", created.id);

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-01）", value: resource },
        start: at(testInfo, 20),
        end: at(testInfo, 40),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });

  test("RSV-NEW-TC-029 別のリソースの承認待ちの予約と同じ時間帯で申請すると、申請できる", async ({
    page,
  }, testInfo) => {
    const other = await d02();
    await existing(testInfo, "RSV-NEW-D-02", other, 20, 40, "承認待ち");
    const resource = await d01();

    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-01）", value: resource },
        start: at(testInfo, 20),
        end: at(testInfo, 40),
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    await expect(
      rowsWith(page, purposeFor(testInfo)),
      "マイ予約一覧に、このテストの利用目的の予約が1件ある",
    ).toHaveCount(1);
  });
});

// ---- 2.9 操作後の結果と画面遷移 ----

test.describe("2.9 操作後の結果と画面遷移", () => {
  test("RSV-NEW-TC-030 承認が不要なリソースで申請すると、マイ予約一覧へ遷移する", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo));
    await submit(page, 10_000);

    await evidence(page, "マイ予約一覧");
    await expect
      .soft(page, "申請のあと、マイ予約一覧（/reservations）へ遷移している")
      .toHaveURL(MY_LIST_URL);
    await expect(
      page.getByRole("heading", { name: "マイ予約", level: 1 }),
      "マイ予約一覧の見出しが表示されている",
    ).toBeVisible();
  });

  test("RSV-NEW-TC-031 承認が不要なリソースで申請すると、マイ予約一覧で承認済みと表示される", async ({
    page,
  }, testInfo) => {
    await page.goto("/reservations/new");
    await fillForm(page, await basicInput(testInfo));
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    const rows = rowsWith(page, purposeFor(testInfo));
    await expect.soft(rows, "マイ予約一覧に、このテストの利用目的の予約が1件ある").toHaveCount(1);
    await expect(rows, "マイ予約一覧で、その予約が承認済みと表示されている").toContainText(
      "承認済み",
    );
  });

  test("RSV-NEW-TC-032 承認が必要なリソースで申請すると、マイ予約一覧で承認待ちと表示される", async ({
    page,
  }, testInfo) => {
    const resource = await d02();
    await page.goto("/reservations/new");
    await fillForm(
      page,
      await basicInput(testInfo, {
        resource: { label: "リソース（RSV-NEW-D-02）", value: resource },
      }),
    );
    await submitExpectingSuccess(page);

    await evidence(page, "マイ予約一覧");
    const rows = rowsWith(page, purposeFor(testInfo));
    await expect.soft(rows, "マイ予約一覧に、このテストの利用目的の予約が1件ある").toHaveCount(1);
    await expect(rows, "マイ予約一覧で、その予約が承認待ちと表示されている").toContainText(
      "承認待ち",
    );
  });
});

// ---- 2.10 ロールによる違い ----

test.describe("2.10 ロールによる違い", () => {
  test.use({ storageState: "playwright/.auth/admin.json" });

  test("RSV-NEW-TC-033 ADMIN で開くと、選択肢に無効なリソースが含まれない", async ({ page }) => {
    const active = await d01();
    const inactive = await findOrCreateInactiveResource();
    await usedValue("有効なリソース（RSV-NEW-D-01）", active.name);
    await usedValue("無効なリソース（RSV-NEW-D-03）", inactive.name);

    await page.goto("/reservations/new");
    await page.getByRole("combobox").click();

    await evidence(page, "リソース選択の選択肢");
    await expect(
      option(page, inactive.name),
      "リソース選択の選択肢に、無効なリソース（RSV-NEW-D-03）がない",
    ).toHaveCount(0);
  });
});
