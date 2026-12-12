# Application Design（統合版）

CSV 帳票出力（UC-09）の設計。詳細は同じフォルダの `components.md`、`component-methods.md`、`services.md`、`component-dependency.md` を参照。

- 返し方: `ResponseEntity<byte[]>`（全件を JOIN FETCH で取得し一括）
- CSV 生成: 手書き `CsvWriter`（RFC 4180、CSV インジェクション対策、依存追加なし）
- 認可: `ReportController` に `@PreAuthorize("hasRole('ADMIN')")`
- frontend: Route Handler で中継し、`<a href>` でダウンロード。画面は `/admin/reservations`
- 状態列: 日本語ラベル（画面の `labels.ts` と同じ表記: ドラフト・承認待ち・承認済み・却下・キャンセル済み）。絞り込みの `status` は enum の値のまま
- 画面の最小構成: 絞り込みフォームとボタンのみ（予約一覧の表示は含めない）。変更したい場合は承認時に指示する

## 新規 / 変更ファイル（予定）
- backend: `ReportController`、`ReportService`、`CsvWriter`、`ReservationRepository`（追加）、テスト 3 本
- frontend: Route Handler、`api-client.ts`（追加）、`admin/reservations/page.tsx`、`ReservationCsvForm`、`nav-items.ts`（追加）、テスト
- spec: `api-spec.md`、`screen-spec.md`、`requirements.md`
