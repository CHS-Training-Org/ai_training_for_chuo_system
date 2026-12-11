import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { RESERVATION_STATUS_LABELS } from "@/lib/labels";

/** 選択肢に出すステータス。ドラフトは出さない（API は明示すれば DRAFT も返せるが、UI では出さない）。 */
const STATUS_OPTIONS = ["PENDING", "APPROVED", "REJECTED", "CANCELLED"] as const;

/**
 * 帳票出力画面（screen-spec.md §帳票出力 /admin/reports 準拠）。
 *
 * ADMIN 専用（親 admin/layout.tsx でロールガード済み）。
 * JavaScript を使わないネイティブの GET フォームで、BFF の Route Handler
 * （`/api/reports/reservations/csv`）を呼ぶ。レスポンスが `Content-Disposition: attachment` のため、
 * ブラウザは画面を遷移せずに CSV を保存する。
 */
export default function AdminReportsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">帳票出力</h1>
        <p className="text-sm text-muted-foreground">
          予約一覧を CSV ファイルでダウンロードします。
        </p>
      </div>

      <form
        method="GET"
        action="/api/reports/reservations/csv"
        className="max-w-xl space-y-6 rounded-lg border p-6"
      >
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div className="space-y-2">
            <Label htmlFor="report-from">開始日（から）</Label>
            <Input id="report-from" name="from" type="date" />
          </div>
          <div className="space-y-2">
            <Label htmlFor="report-to">開始日（まで）</Label>
            <Input id="report-to" name="to" type="date" />
          </div>
        </div>

        <fieldset className="space-y-2">
          <legend className="text-sm font-medium">ステータス</legend>
          <div className="flex flex-wrap gap-x-6 gap-y-2">
            {STATUS_OPTIONS.map((status) => (
              <label key={status} className="flex items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  name="status"
                  value={status}
                  defaultChecked
                  className="size-4 rounded border-input"
                />
                {RESERVATION_STATUS_LABELS[status]}
              </label>
            ))}
          </div>
        </fieldset>

        <p className="text-sm text-muted-foreground">
          期間は予約の開始日で絞り込みます。ステータスを選ばない場合は、ドラフトを除くすべてが対象です。
        </p>

        <Button type="submit">CSV ダウンロード</Button>
      </form>
    </div>
  );
}
