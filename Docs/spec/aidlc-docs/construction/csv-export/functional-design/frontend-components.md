# Frontend Components: csv-export

## コンポーネント階層
- `app/(authenticated)/admin/reservations/page.tsx`（Server Component）
  - 見出し「予約管理」、説明文
  - `ReservationCsvForm`（Client Component）

## ReservationCsvForm
- **State**: `from: string`、`to: string`、`statuses: string[]`（いずれも初期値は空）
- **入力**: 期間（`<input type="date">` 2 つ）、ステータス（チェックボックス 5 つ。表示は日本語ラベル、値は enum）
- **検証**: `from` と `to` が両方あり `from > to` なら、エラー文言を表示し、ボタンを無効化する（backend の 400 とは別にクライアントで先に防ぐ）
- **ダウンロード**: 「CSV ダウンロード」ボタンは `<a href="/api/admin/reports/reservations?from=..&to=..&status=..&status=.." download>` 。値のあるパラメータだけを付ける
- **状態管理**: ローカル state のみ（Zustand は使わない）

## Route Handler: `GET /api/admin/reports/reservations`
- クエリをそのまま backend の `/api/reports/reservations/csv` に渡す
- 成功: backend の `Content-Type`、`Content-Disposition`、本文（バイト列）をそのまま返す
- 失敗（400 / 401 / 403）: backend のステータスと JSON 本文をそのまま返す

## API 連携
| 呼び出し元 | 呼び出し先 |
|---|---|
| Route Handler | `GET /api/reports/reservations/csv`（Bearer JWT） |

## メニュー
`nav-items.ts` の ADMIN 項目に `{ label: "予約管理", href: "/admin/reservations" }` を追加（`navItemsForRole` のテストも更新）。
