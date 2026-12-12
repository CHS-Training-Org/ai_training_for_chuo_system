/**
 * 予約 CSV ダウンロードのリンク組み立て（screen-spec.md §帳票出力 `/admin/reservations` 準拠）。
 *
 * ブラウザは `<a href download>` でこの URL（Route Handler）に GET し、Route Handler が backend の
 * `GET /api/reports/reservations/csv` を呼ぶ。値のあるパラメータだけを付ける。
 */

/** Route Handler のパス（`src/app/api/admin/reports/reservations/route.ts`）。 */
export const RESERVATION_CSV_PATH = "/api/admin/reports/reservations";

export interface ReservationCsvFilter {
  /** 開始日の下限（yyyy-MM-dd）。空文字は未指定。 */
  from?: string;
  /** 開始日の上限（yyyy-MM-dd）。空文字は未指定。 */
  to?: string;
  /** ステータス（enum の値）。空配列は全ステータス。 */
  statuses?: string[];
}

/** ダウンロード用の URL を組み立てる。 */
export function buildReservationCsvHref(filter: ReservationCsvFilter): string {
  const params = new URLSearchParams();
  if (filter.from) params.set("from", filter.from);
  if (filter.to) params.set("to", filter.to);
  for (const status of filter.statuses ?? []) {
    params.append("status", status);
  }
  const query = params.toString();
  return query ? `${RESERVATION_CSV_PATH}?${query}` : RESERVATION_CSV_PATH;
}

/**
 * 開始日が終了日より後なら true。
 *
 * どちらか一方が未指定のときは false。`yyyy-MM-dd` は文字列比較で日付順になる。
 */
export function isPeriodReversed(from?: string, to?: string): boolean {
  return Boolean(from) && Boolean(to) && (from as string) > (to as string);
}
