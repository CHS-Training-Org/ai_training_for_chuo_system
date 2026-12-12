# Business Logic Model: csv-export

## 処理フロー（ReportService.exportReservations）
1. 入力検証: `from` と `to` が両方あり `from > to` なら `ValidationException`（400、`VALIDATION_ERROR`）
2. 期間の変換: `fromAt = from.atStartOfDay()`、`toAt = to.plusDays(1).atStartOfDay()`（開始日時 < toAt の排他的な上限にする。`to` の日の 23:59:59.999 を取りこぼさない）。未指定の側は条件なし
3. ステータス: 未指定または空なら全ステータス（DRAFT を含む）
4. 取得: `findForReport(fromAt, toAt, statuses)`（開始日時の昇順、同一なら ID の昇順、JOIN FETCH）
5. 行変換: 7 列（後述）
6. CSV 化: `CsvWriter.write`（CRLF 区切り）
7. バイト列: 先頭に UTF-8 の BOM（EF BB BF）を付ける
8. ファイル名: `reservations_yyyyMMdd.csv`（実行日。サーバーの日付）

## 列定義
| # | ヘッダ | 値 |
|---|---|---|
| 1 | 予約ID | `id`（UUID 文字列） |
| 2 | リソース名 | `resource.name` |
| 3 | 申請者名 | `requester.name` |
| 4 | 開始日時 | `startAt` を `yyyy-MM-dd HH:mm` |
| 5 | 終了日時 | `endAt` を `yyyy-MM-dd HH:mm` |
| 6 | 目的 | `purpose` |
| 7 | 承認状態 | ステータスの日本語ラベル |

## ステータスの日本語ラベル
DRAFT=ドラフト、PENDING=承認待ち、APPROVED=承認済み、REJECTED=却下、CANCELLED=キャンセル済み（frontend の `labels.ts` と同じ）

## HTTP 応答
- 200: `Content-Type: text/csv; charset=UTF-8`、`Content-Disposition: attachment; filename="reservations_yyyyMMdd.csv"`
- 0 件でも 200（ヘッダ行のみ）
- 400: `from > to`、`from` / `to` の形式不正（`yyyy-MM-dd`）、不正な `status` の値
- 401 / 403: 認証なし / ADMIN 以外
