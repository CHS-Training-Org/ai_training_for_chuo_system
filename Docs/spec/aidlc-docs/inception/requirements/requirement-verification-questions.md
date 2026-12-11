# 要件確認質問（csv-export）

対象シート: `docs-next/docs/spec/enhancements/intermediate/csv-export.md`
各質問の `[Answer]:` の後ろに、選択肢の記号（A, B, ...）を書いてください。「Other」を選ぶ場合は、記号 X のあとに内容を書いてください。
「おすすめ」は私の提案です。理由も添えてあります。

## Question 1

シートの背景は「予約一覧・利用実績」ですが、要件（RPT-01〜05）と API は予約一覧の CSV だけです。今回の出力対象はどうしますか？

A) 予約一覧のみ（`GET /api/reports/reservations/csv`）。利用実績の集計は別課題 usage-statistics に任せる（おすすめ。要件と受入条件がすべて予約一覧だけで書かれているため）

B) 予約一覧に加えて、利用実績の CSV も今回作る

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

`from` / `to`（出力対象期間）は、予約のどの日時に対する条件にしますか？

A) 予約の開始日時（`startAt`）が `from` 以上 `to` 以下

B) 予約の時間帯が期間と少しでも重なるもの（`startAt <= to` かつ `endAt >= from`）

C) 申請日時（`createdAt`）が期間内

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

`from` / `to` の形式と、`to` の扱いはどうしますか？

A) 日付（`yyyy-MM-dd`）。`to` はその日の終わりまで含める（`from` は 0:00 から、`to` は翌日 0:00 の手前まで）。どちらも省略可（おすすめ。管理者が日付で指定するため）

B) 日時（ISO 8601、`api-spec.md` の日時フォーマットに合わせる）。`to` はちょうどその時刻まで

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4

`status` を省略したとき、DRAFT（下書き）の予約は CSV に含めますか？

A) 含めない。DRAFT 以外（PENDING / APPROVED / REJECTED / CANCELLED）を出力する（おすすめ。下書きは申請前のため、帳票の対象外とみなせる）

B) 含める。全ステータスを出力する

C) `status` を指定したときだけ DRAFT も指定できる（省略時は DRAFT を除く）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 5

`status` は複数指定できますか？（既存の `GET /api/reservations` は `?status=A&status=B` の繰り返し指定）

A) 既存に合わせて複数指定できる（おすすめ。API の一貫性）

B) 1 つだけ指定できる

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

CSV の「承認状態」列と、日時の書き方はどうしますか？

A) 承認状態は日本語ラベル（例: 承認待ち・承認済み。フロントの `labels.ts` と同じ表記）、日時は `yyyy-MM-dd HH:mm`（Excel で読みやすい。おすすめ）

B) 承認状態は enum の値のまま（`PENDING` 等）、日時は ISO 8601。機械処理向け

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 7

CSV の行の並び順は？

A) 開始日時の昇順、同じなら予約 ID の昇順（おすすめ。毎回同じ順になる）

B) 開始日時の降順

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 8

バックエンドの返し方はどうしますか？（シートの AI 活用ポイントにある実装選択）

A) `StreamingResponseBody` で逐次書き出す。件数が多くてもメモリを使い過ぎない

B) `ResponseEntity<byte[]>` で一括して返す。実装が単純で、テストもしやすい

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 9

CSV 生成の方法はどうしますか？

A) 手書き（`StringBuilder` 等）。ライブラリを追加しない。カンマ・引用符・改行のエスケープは自前で実装してテストする（おすすめ。列が 7 つで単純なため）

B) `opencsv` を依存に追加する

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 10

「利用目的」などの文字列が `=` `+` `-` `@` で始まると、Excel で数式として実行される恐れがあります（CSV インジェクション）。対策はどうしますか？

A) 先頭がそれらの文字なら、先頭に `'` を付けて無害化する。ユニットテストで確認する（おすすめ）

B) 対策しない。管理者向けの社内機能なので不要とする

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 11

フロントエンドの「CSV ダウンロード」ボタンは、どこに置きますか？

現在の管理者向けページは `/admin/resources` と `/admin/users` だけで、予約の管理者ページはありません。

A) 新しい管理者ページ `/admin/reports` を作り、期間・ステータスの入力欄とボタンを置く。サイドナビの ADMIN メニューに「帳票出力」を追加する（おすすめ。受入条件の「絞り込んで出力」を置く場所が確保できる）

B) 既存の `/admin/resources` に置く（シートの「`/admin/resources` または管理者向けページ」の前者）

C) マイ予約 `/reservations` に ADMIN だけに見えるボタンとして置く

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 12

ブラウザへのダウンロードの経路はどうしますか？（`api-client.ts` は JSON 専用で、CSV はそのまま通せません）

A) Next.js の Route Handler（例: `/api/reports/reservations/csv`）を BFF として作り、サーバー側で JWT を付けて BE を呼び、CSV をそのまま返す。ボタンは `<a href>`（絞り込みはクエリ文字列）でダウンロードする（おすすめ。大きなファイルでもブラウザが直接保存できる）

B) Server Action で CSV 文字列を受け取り、クライアントで Blob にしてダウンロードする

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 13

ダウンロードするファイル名は？

A) `reservations_yyyyMMdd.csv`（出力日。例: `reservations_20261211.csv`）。`Content-Disposition` で指定する（おすすめ）

B) `reservations.csv` 固定

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 14

対象期間の指定が不正なとき（`from` が `to` より後、日付の形式が不正）の扱いは？

A) 400（バリデーションエラー）を既存の共通エラー形式 `{code, message}` で返す（おすすめ）

B) 空の CSV（ヘッダ行のみ）を返す

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 15

絞り込みの結果が 0 件のときの CSV は？

A) ヘッダ行のみの CSV を返す（200）（おすすめ。Excel で開いても列名が分かる）

B) 404 を返す

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 16: Security Extensions

Should security extension rules be enforced for this project?

A) Yes — enforce all SECURITY rules as blocking constraints (recommended for production-grade applications)

B) No — skip all SECURITY rules (suitable for PoCs, prototypes, and experimental projects)

X) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 17: Resiliency Extensions

Should the resiliency baseline be applied to this project?

**What this extension is.** Enabling it applies a set of **directional, design-time best practices** for building resilient systems, derived from the **AWS Well-Architected Framework (Reliability Pillar)**. It covers fault tolerance, high availability, observability, and recoverability.

**What this extension is NOT.** It does **not** make your workload production-ready, nor certify any availability, RTO, or RPO target.

A) Yes — apply the resiliency baseline as directional best practices and design-time guidance

B) No — skip the resiliency baseline (suitable for PoCs, prototypes, and experimental projects)

X) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 18: Property-Based Testing Extension

Should property-based testing (PBT) rules be enforced for this project?

A) Yes — enforce all PBT rules as blocking constraints

B) Partial — enforce PBT rules only for pure functions and serialization round-trips（CSV のエスケープ処理はこれにあたる）

C) No — skip all PBT rules (suitable for simple CRUD applications, UI-only projects, or thin integration layers)

X) Other (please describe after [Answer]: tag below)

[Answer]: B
