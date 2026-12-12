import { ReservationCsvForm } from "./ReservationCsvForm";

/**
 * 予約管理画面（screen-spec.md §帳票出力 /admin/reservations 準拠）。
 *
 * ADMIN 専用（親 admin/layout.tsx でロールガード済み）。
 * 期間とステータスで絞り込んだ予約一覧を CSV ファイルとしてダウンロードする。
 * 画面内に予約の一覧は表示しない。
 */
export default function AdminReservationsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">予約管理</h1>
        <p className="text-sm text-muted-foreground">
          予約一覧を CSV ファイルでダウンロードします。期間は予約の開始日が基準です。
        </p>
      </div>

      <ReservationCsvForm />
    </div>
  );
}
