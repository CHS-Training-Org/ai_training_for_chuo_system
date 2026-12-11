# Business Rules（csv-export）

## BR-1 認可
- BR-1.1 `GET /api/reports/reservations/csv` は ADMIN のみ。MEMBER / APPROVER は 403（`FORBIDDEN`）。
- BR-1.2 認可は `@PreAuthorize("hasRole('ADMIN')")`（`ResourceController` と同じ流儀）。FE の `admin/layout.tsx` は見た目のガードで、真の防御は BE。
- BR-1.3 未認証は 401（既存）。

## BR-2 入力
| 項目 | 規則 | 違反時 |
|---|---|---|
| `from` | 任意。`yyyy-MM-dd`（`@DateTimeFormat(iso = DATE)`） | 400 `VALIDATION_ERROR`（既存の型不一致ハンドラ） |
| `to` | 任意。`yyyy-MM-dd` | 同上 |
| `from` と `to` | 両方あるとき `from <= to` | 400 `VALIDATION_ERROR`、メッセージ「from は to 以前の日付を指定してください」（`ValidationException`） |
| `status` | 任意、複数可。`ReservationStatus` の値 | 400 `VALIDATION_ERROR`（enum 変換エラー） |
| ページング | なし（`page`・`size` は受け付けない） | — |

## BR-3 抽出
- BR-3.1 対象は全員の予約（ADMIN のみが呼べるため、所有者による絞り込みはしない）。
- BR-3.2 期間は `startAt` に対して半開区間（`from` の 0:00 以上、`to` の翌日 0:00 未満）。
- BR-3.3 `status` 省略時は DRAFT を除く 4 つ。明示された DRAFT は含める。
- BR-3.4 並び順は `startAt` 昇順、同じ場合は `id` 昇順。
- BR-3.5 0 件ならヘッダ行のみ（200）。404 にしない。

## BR-4 CSV の書式
- BR-4.1 文字コード UTF-8、先頭に BOM（`EF BB BF`）。BOM は 1 回だけ。
- BR-4.2 ヘッダ行（固定）: `予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態`
- BR-4.3 行区切りは `\r\n`（RFC 4180）。最後の行の後ろにも `\r\n` を付ける。
- BR-4.4 区切りは `,`。セルが `,` `"` `\r` `\n` のいずれかを含むなら、`"` で囲み、内部の `"` は `""` にする。含まなければ囲まない。
- BR-4.5 日時は `yyyy-MM-dd HH:mm`（`LocalDateTime` をそのまま整形。秒以下は切り捨て。タイムゾーン変換なし）。
- BR-4.6 承認状態は日本語ラベル（`labels.ts` と同一）: DRAFT=ドラフト、PENDING=承認待ち、APPROVED=承認済み、REJECTED=却下、CANCELLED=キャンセル済み。
- BR-4.7 予約 ID は UUID の標準表記（ハイフン付き 36 文字）。
- BR-4.8 `null` のセルは空文字（今回の 7 列は `NOT NULL` だが、防御として扱う）。

## BR-5 CSV インジェクション対策
- BR-5.1 順序: ①対策（`sanitize`）→ ②エスケープ（BR-4.4）。
- BR-5.2 セルの先頭 1 文字が `=` `+` `-` `@` のとき、先頭に `'` を付ける。
- BR-5.3 全セルの文字列に同じ規則を適用する（列ごとの例外を作らない）。
- BR-5.4 すでに先頭が `'` の値には何もしない（二重に付けない）。
- BR-5.5 ここで扱う文字は要件の 4 文字のみ（タブ・CR 始まりは範囲外。Workflow Planning の範囲を超えるため要件として追加しない）。

## BR-6 ファイル名とヘッダ
- BR-6.1 `Content-Type: text/csv;charset=UTF-8`
- BR-6.2 `Content-Disposition: attachment; filename="reservations_yyyyMMdd.csv"`（`yyyyMMdd` は出力日、サーバーの現在日付）。`ContentDisposition.attachment().filename(...)` で組み立てる。
- BR-6.3 `Cache-Control: no-store`（個人情報を含む帳票のため）。

## BR-7 エラー
- BR-7.1 検証エラーはレスポンス開始前に確定し、既存の `{code, message}` 形式で 400。
- BR-7.2 書き出し中の例外はログに記録して接続を異常終了させる（ステータスは変えられない）。
- BR-7.3 クライアントの切断は DEBUG ログのみ。

## BR-8 フロントエンドの規則
- BR-8.1 Route Handler は `from`・`to`・`status` のみ BE に転送する（ホワイトリスト）。他のクエリは捨てる。
- BR-8.2 JWT が取れなければ 401 の JSON `{code: "UNAUTHORIZED", message}` を返す。
- BR-8.3 BE のステータスと本文を変えずに返す（Q6=A）。成功時は `Content-Type` と `Content-Disposition` を引き継ぎ、本文をストリームのまま渡す（全体をメモリに読まない）。
- BR-8.4 BE に接続できないときは 502 の JSON `{code: "BAD_GATEWAY", message}`。
