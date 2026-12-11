# Functional Design Plan（ユニット: csv-export）

入力: `requirements.md`（FR-01〜FR-15、NFR-01〜NFR-05、TR-01〜TR-05）、Reverse Engineering の成果物
注: Application Design と Units Generation はスキップのため、ユニットは縦切り 1 本（`csv-export`）。コンポーネントの形はこのステージで定める。

## 計画（チェックボックス）

- [x] Step 1: ユニットの文脈を整理（既存コードの再利用点・制約を確認）
- [x] Step 2: 本計画の作成
- [x] Step 3: 確認質問の作成（下記）
- [x] Step 5: 回答の分析と、曖昧さの解消
- [x] Step 6-1: `business-logic-model.md`（処理フロー、期間の半開区間、ストリーミングとトランザクション、テスト可能な性質 = PBT-01）
- [x] Step 6-2: `business-rules.md`（絞り込み・エスケープ・インジェクション対策・エラーの規則）
- [x] Step 6-3: `domain-entities.md`（新規の値オブジェクト・DTO・Repository 契約。DB スキーマ変更なし）
- [x] Step 6-4: `frontend-components.md`（`/admin/reports` と Route Handler）
- [ ] Step 7-9: 完了メッセージ（提示済み）、承認、状態更新

## 調査で分かった設計上の制約（質問の背景）

- `application.yml` は `spring.jpa.open-in-view: false`。`StreamingResponseBody` は Controller の戻り後に別スレッドで実行されるため、書き出しの間は Service のトランザクションがない。`Reservation.resource` と `requester` は LAZY で、そのままでは `LazyInitializationException` になる。
- 既存の `GlobalExceptionHandler` は `MethodArgumentTypeMismatchException`（日付・enum の形式不正）を 400 `VALIDATION_ERROR` にし、`ValidationException` も 400 にする。`from > to` は `ValidationException` で扱える。
- `api-client.ts` は JSON 専用。Route Handler は `getAccessToken`（`session.ts`）と `fetch` で BE を直接呼ぶ。

## 確認質問

各質問の `[Answer]:` の後ろに記号を書いてください。「おすすめ」は私の提案です。

## Question 1

ストリーミング書き出しの間の DB アクセス（LAZY 関連を含む）をどう扱いますか？

A) 一定件数（例: 500 件）ずつページを読み、1 ページごとに短い読み取り専用トランザクションで JOIN FETCH 取得 → DTO 化 → 書き出す。メモリは 500 件分に抑えられ、長いトランザクションや開いたままのカーソルがない。並びは `startAt, id` の昇順で固定する（おすすめ）

B) 書き出し全体を 1 つの読み取り専用トランザクションで包み、`Stream<Reservation>`（JPA のストリーム）を使って 1 件ずつ書く。スナップショットとして一貫するが、トランザクションと DB 接続を長く保持する

C) 1 つのトランザクションで全件を DTO に変換してから、メモリ上のリストを書き出す。実装は単純だが、件数が多いとメモリを使う（NFR-01 の趣旨から外れる）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

Q1 で A を選ぶ場合の 1 ページの件数は？（B・C を選んだ場合は A を選んでおいてください）

A) 500 件固定（定数。おすすめ）

B) 1000 件固定

C) 設定値（`application.yml`）で変えられる。既定 500

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

書き出しの途中で例外（DB 障害など）が起きたときの扱いは？（すでに 200 とヘッダを送っているため、ステータスは変えられません）

A) エラーをログに記録し、例外を再スローして接続を異常終了させる。ブラウザはダウンロード失敗として扱い、途中までのファイルを正常な CSV と誤認しにくい（おすすめ）

B) エラーをログに記録し、そこまでの CSV をそのまま正常終了で返す（利用者は欠けに気づけない）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4

`/admin/reports` のステータスの選択肢（チェックボックス）はどうしますか？

A) PENDING / APPROVED / REJECTED / CANCELLED の 4 つ。初期状態はすべてチェック。DRAFT は出さない（API は明示指定すれば DRAFT も返せるが、UI では出さない。おすすめ）

B) DRAFT も含めた 5 つ。初期状態は DRAFT 以外がチェック

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 5

`/admin/reports` のフォームの作りは？

A) `<form method="GET" action="/api/reports/reservations/csv">` のネイティブフォーム。入力欄（`from`・`to`・`status` のチェックボックス）の `name` をそのままクエリ文字列にする。JavaScript なしで動く Server Component 中心の作り（おすすめ。ブラウザが直接ダウンロードでき、BFF を通る）

B) クライアントコンポーネント（React Hook Form + Zod）で入力を検証し、`<a href>` を組み立ててダウンロードする。`from > to` を送信前に画面で検知できる

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

Route Handler で BE がエラー（403 / 400 など）を返したときの扱いは？

A) BE のステータスと JSON 本文（`{code, message}`）をそのままブラウザに返す。新しいタブやダウンロード欄にエラー JSON が出る。ネイティブフォームの素直な挙動で、実装も最小（おすすめ）

B) エラーのとき `/admin/reports?error=<code>` にリダイレクトし、画面にエラーメッセージを出す

X) Other (please describe after [Answer]: tag below)

[Answer]: A
