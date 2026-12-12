"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { buildReservationCsvHref, isPeriodReversed } from "@/lib/csv-report";
import { RESERVATION_STATUS_LABELS } from "@/lib/labels";

/** チェックボックスに並べるステータス（enum の値）。 */
const STATUS_OPTIONS = ["DRAFT", "PENDING", "APPROVED", "REJECTED", "CANCELLED"] as const;

/**
 * 予約 CSV の絞り込みフォームとダウンロードボタン（クライアントコンポーネント）。
 *
 * 期間（開始日の範囲）とステータスを入力し、「CSV ダウンロード」を押すと
 * Route Handler（`/api/admin/reports/reservations`）からファイルをダウンロードする。
 * 開始日が終了日より後のときはエラーを表示し、ボタンを無効にする。
 */
export function ReservationCsvForm() {
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [statuses, setStatuses] = useState<string[]>([]);

  const reversed = isPeriodReversed(from, to);

  function toggleStatus(status: string, checked: boolean) {
    setStatuses((current) =>
      checked ? [...current, status] : current.filter((s) => s !== status),
    );
  }

  return (
    <form onSubmit={(e) => e.preventDefault()} className="space-y-4 rounded-lg border bg-card p-4">
      <h2 className="text-sm font-semibold">出力条件</h2>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <div className="space-y-1">
          <Label htmlFor="csv-from">開始日（から）</Label>
          <Input
            id="csv-from"
            type="date"
            value={from}
            onChange={(e) => setFrom(e.target.value)}
            aria-invalid={reversed}
          />
        </div>
        <div className="space-y-1">
          <Label htmlFor="csv-to">開始日（まで）</Label>
          <Input
            id="csv-to"
            type="date"
            value={to}
            onChange={(e) => setTo(e.target.value)}
            aria-invalid={reversed}
          />
        </div>
      </div>

      {reversed && (
        <p role="alert" className="text-sm text-destructive">
          開始日は終了日以前の日付を指定してください。
        </p>
      )}

      <fieldset className="space-y-2">
        <legend className="text-sm font-medium">ステータス（未選択なら全ステータス）</legend>
        <div className="flex flex-wrap gap-x-4 gap-y-2">
          {STATUS_OPTIONS.map((status) => (
            <label key={status} className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                name="status"
                value={status}
                checked={statuses.includes(status)}
                onChange={(e) => toggleStatus(status, e.target.checked)}
              />
              {RESERVATION_STATUS_LABELS[status]}
            </label>
          ))}
        </div>
      </fieldset>

      {reversed ? (
        <Button type="button" size="sm" disabled>
          CSV ダウンロード
        </Button>
      ) : (
        <Button asChild size="sm">
          <a href={buildReservationCsvHref({ from, to, statuses })} download>
            CSV ダウンロード
          </a>
        </Button>
      )}
    </form>
  );
}
