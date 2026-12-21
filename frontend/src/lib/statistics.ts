/**
 * 利用実績画面（/admin/statistics）の純関数（screen-spec.md §統計）。
 *
 * 時刻はテストで固定できるよう引数で受け取る。
 */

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
