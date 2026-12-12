/**
 * 予約 CSV ダウンロードのリンク組み立ての単体テスト
 * screen-spec.md §帳票出力 `/admin/reservations` 準拠
 */
import { describe, it, expect } from "vitest";
import { buildReservationCsvHref, isPeriodReversed, RESERVATION_CSV_PATH } from "@/lib/csv-report";

describe("buildReservationCsvHref", () => {
  it("条件が何もないときは、クエリなしのパスを返す", () => {
    expect(buildReservationCsvHref({})).toBe(RESERVATION_CSV_PATH);
  });

  it("空文字と空配列は条件として付けない", () => {
    expect(buildReservationCsvHref({ from: "", to: "", statuses: [] })).toBe(RESERVATION_CSV_PATH);
  });

  it("期間とステータスを、値のあるものだけクエリに付ける", () => {
    const href = buildReservationCsvHref({ from: "2026-12-01", to: "2026-12-31" });

    expect(href).toBe(`${RESERVATION_CSV_PATH}?from=2026-12-01&to=2026-12-31`);
  });

  it("ステータスは複数のとき、キーを繰り返して付ける", () => {
    const href = buildReservationCsvHref({ statuses: ["PENDING", "APPROVED"] });
    const params = new URL(href, "http://localhost").searchParams;

    expect(params.getAll("status")).toEqual(["PENDING", "APPROVED"]);
  });

  it("片方の日付だけでも付けられる", () => {
    expect(buildReservationCsvHref({ from: "2026-12-01" })).toBe(
      `${RESERVATION_CSV_PATH}?from=2026-12-01`,
    );
  });
});

describe("isPeriodReversed", () => {
  it("開始日が終了日より後なら true", () => {
    expect(isPeriodReversed("2026-12-31", "2026-12-01")).toBe(true);
  });

  it("同じ日なら false", () => {
    expect(isPeriodReversed("2026-12-15", "2026-12-15")).toBe(false);
  });

  it("開始日が終了日より前なら false", () => {
    expect(isPeriodReversed("2026-12-01", "2026-12-31")).toBe(false);
  });

  it("どちらかが未指定なら false", () => {
    expect(isPeriodReversed("2026-12-31", "")).toBe(false);
    expect(isPeriodReversed("", "2026-12-01")).toBe(false);
    expect(isPeriodReversed(undefined, undefined)).toBe(false);
  });
});
