/**
 * 利用実績画面（/admin/statistics）の純関数（screen-spec.md §統計）。
 *
 * 時刻はテストで固定できるよう引数で受け取る。
 * クライアントコンポーネントからも読まれるため、api-client などサーバー専用の依存は持ち込まない
 * （Server Action を呼ぶ処理は statistics-server.ts）。
 */

import type { ResourceUsageResponse } from "@/lib/types/api";

const TOKYO_YEAR_MONTH = new Intl.DateTimeFormat("en-CA", {
  timeZone: "Asia/Tokyo",
  year: "numeric",
  month: "2-digit",
});

function pad2(n: number): string {
  return String(n).padStart(2, "0");
}

/**
 * now を含む Asia/Tokyo の月の範囲（当月 1 日 00:00〜翌月 1 日 00:00）を返す。
 *
 * 実行環境のタイムゾーンによらず、日本時間の年月で区切る。
 * 戻り値は datetime-local の値と同じ "YYYY-MM-DDTHH:mm" 形式。
 *
 * @example currentMonthRangeTokyo(new Date("2026-11-30T16:00:00Z"))
 *   // => { from: "2026-12-01T00:00", to: "2027-01-01T00:00" }
 */
export function currentMonthRangeTokyo(now: Date): { from: string; to: string } {
  const parts = TOKYO_YEAR_MONTH.formatToParts(now);
  const year = Number(parts.find((p) => p.type === "year")?.value);
  const month = Number(parts.find((p) => p.type === "month")?.value);

  const nextYear = month === 12 ? year + 1 : year;
  const nextMonth = month === 12 ? 1 : month + 1;

  return {
    from: `${year}-${pad2(month)}-01T00:00`,
    to: `${nextYear}-${pad2(nextMonth)}-01T00:00`,
  };
}

/**
 * 分を時間に直し、小数 1 桁の文字列で返す。
 *
 * @example minutesToHours(90) // => "1.5"
 */
export function minutesToHours(minutes: number): string {
  return (minutes / 60).toFixed(1);
}

/**
 * 集計する期間を決める。URL の from・to が両方そろっていればその値、
 * そうでなければ（片方だけ・両方なし）当月（Asia/Tokyo 基準）。
 */
export function resolvePeriod(
  params: { from?: string; to?: string },
  now: Date,
): { from: string; to: string } {
  return params.from && params.to
    ? { from: params.from, to: params.to }
    : currentMonthRangeTokyo(now);
}

export interface ChartRow {
  name: string;
  value: number;
}

/**
 * グラフ用の行を組み立てる。件数は reservationCount、時間は totalMinutes（分）を時間に直した値。
 * 並び順は入力（API の順）のまま。
 */
export function buildChartRows(data: ResourceUsageResponse[]): {
  countRows: ChartRow[];
  hourRows: ChartRow[];
} {
  return {
    countRows: data.map((d) => ({ name: d.resourceName, value: d.reservationCount })),
    hourRows: data.map((d) => ({
      name: d.resourceName,
      value: Number(minutesToHours(d.totalMinutes)),
    })),
  };
}
