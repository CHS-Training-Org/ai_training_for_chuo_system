# Functional Design 計画: recurring-reservation

作業単位: 繰り返し予約（課題シート `recurring-reservation.md`、Issue #31）。Units Generation をスキップしたため、単位は 1 つです。

## 計画

- [x] Step 1: 作業単位の文脈を把握する（要件定義書 FR-01〜15、Application Design の成果物）
- [x] Step 2: この計画を作成する
- [x] Step 3: 質問に回答してもらう（下記 7 問）
- [x] Step 4: 回答に曖昧さがないかを分析する
- [x] Step 5: `business-logic-model.md` を作成する（一括作成の流れ、日付の生成、重複判定、応答の形）
- [x] Step 6: `business-rules.md` を作成する（日付の生成規則、上限、検証、重複、承認の規則）
- [x] Step 7: `domain-entities.md` を作成する（`Reservation` の追加項目、`RecurrenceType`、`V002` の定義）
- [x] Step 8: `frontend-components.md` を作成する（フォーム、`RecurrenceFields`、スキーマ、Server Action）
- [x] Step 9: 完了メッセージを提示し、承認を得る

## 質問

要件定義書と Application Design で決まっていない、設計上の判断です（Application Design から持ち越した 8 点のうち、判断が必要なもの）。

## Question 1

20 件の上限の判定は、どこで、どう行いますか。

終了日が、遠い未来（たとえば何年も先）の場合、「毎週」だと、生成する件数が非常に多くなります。上限を超えたかを調べるために、全件を生成するのは無駄です。

A) `RecurrenceScheduleGenerator` が、21 件（上限 + 1）に達した時点で、生成を打ち切って返す。`ReservationService` が、21 件目があることで、上限超過を判定し、422 `VALIDATION_ERROR` を返す（日付の計算に、上限の数値を持たせない）

B) `RecurrenceScheduleGenerator` が、上限（20 件）を知っていて、超えたら例外を投げる（上限の数値と判定を、生成の部品に持たせる）

C) Other (please describe after [Answer]: tag below)

[Answer]: C上限を超えている場合は、メッセージを出す。「上限は20件です、件数を超えているため20件分の登録を行います」

## Question 2

重複判定の順序は、どうしますか（課題シートが議論を促している論点です）。

A) 全件チェックしてから保存する。生成した全時間帯を、既存の予約と比較し、さらに生成した時間帯どうしも比較して、1 件も重複がなければ、全件を保存する（保存の前に、すべての重複が分かる。保存した予約が、次のチェックに影響しない）

B) 1 件ずつ、チェックして保存する。重複が見つかった時点で例外を投げ、トランザクションのロールバックで、保存済みの分を取り消す（既存の流れに近い。保存した予約が、次のチェックから見えるかは、永続化の仕組みに依存する）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

（Question 2 の A を選んだ場合）既存予約との重複判定の実装は、どうしますか。

既存の `checkConflict` は、呼び出しのたびに、そのリソースの `PENDING` と `APPROVED` の予約を、全件読み込みます。

A) 既存の `checkConflict` を、生成した時間帯ごとに呼ぶ（最大 20 回、全件を読み込む。既存のコードを変えずに済む）

B) そのリソースの `PENDING` と `APPROVED` の予約を、1 回だけ読み込み、生成した全時間帯を、メモリ上で判定する新しいメソッドを追加する（読み込みは 1 回。既存の `checkConflict` と、判定の処理が重複する）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4

繰り返し設定の持ち方は、どうしますか。

要件では、一括で作ったすべての予約に、同じ `recurrence_type` と `recurrence_until` を保存します（FR-01）。一括で扱う操作（一括変更、一括キャンセル）は、今回は対象外です。

A) 追加のカラムやテーブルは作らない（要件の 2 カラムだけ。同じ繰り返しの予約を、グループとして識別する仕組みは持たない）

B) `series_id`（NULL 可の UUID）を、`reservations` に追加する（同じ繰り返しの予約に、同じ値を持たせる。将来の一括操作に備える）

C) `reservation_series` テーブルを別に作り、`reservations` から参照する（将来の一括操作に備える。V002 の範囲が広がる）

D) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 5

`ReservationController` の戻り値の型は、どうしますか。繰り返さないときは単一、繰り返しのときは配列を返します。

A) `Object` を返す（`@ResponseStatus(CREATED)` のまま。Spring が JSON に変換する）

B) `ResponseEntity<?>` を返し、ステータスの `201 Created` を、明示的に設定する

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

`V002` の `recurrence_type` カラムの定義は、どうしますか。

backend のテストは、H2 で `create-drop`（エンティティから DDL を生成）です。また、既存のテストと `scripts/seed.sql` には、`reservations` に、カラムを列挙して INSERT する SQL があり、新しいカラムは列挙されていません。

A) `NOT NULL DEFAULT 'NONE'` とし、`CHECK`（`NONE` / `WEEKLY` / `MONTHLY`）を付ける。エンティティにも、同じデフォルトを設定して、H2 でも、既存の INSERT が、そのまま動くようにする

B) NULL 可にする（NULL は `NONE` とみなす。アプリ側で解釈する）

C) `NOT NULL`、デフォルトなしにする（既存のテストと `seed.sql` の INSERT を、すべて修正する）

D) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 7

繰り返し予約の申請が成功したあと、画面はどうしますか。

A) 既存と同じく、予約一覧に遷移する（繰り返しでも、作成した件数は、表示しない）

B) 予約一覧に遷移し、「N 件の予約を作成しました」というメッセージを、表示する

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## 追加質問（回答の分析で見つかった点）

Question 1 の回答「上限を超えている場合は、メッセージを出す。『上限は20件です、件数を超えているため20件分の登録を行います』」について、確認します。

承認済みの要件定義書（FR-05）は、「生成件数が 20 件を超える場合は、予約を作らず、422 `VALIDATION_ERROR` を返す」と定めています。回答は、これとは別の動作（超えていても、20 件分を登録する）です。

## Question 8

上限（20 件）を超える場合の動作は、どちらにしますか。

A) 要件を変更する。20 件を超える場合は、エラーにせず、先頭の予約から 20 件だけを登録し、超過分は登録しない。登録した旨を、利用者にメッセージで知らせる（要件定義書の FR-05 を、この内容に更新する）

B) 元の要件のままにする。20 件を超える場合は、予約を 1 件も作らず、422 `VALIDATION_ERROR` を返し、フォームにエラーメッセージを表示する

C) Other (please describe after [Answer]: tag below)

[Answer]: Bだが、メッセージで

「20件以上のまとめた登録は行えません。」のようななぜダメだったかのメッセージが表示されるようにする

## Question 9

（Question 8 で A を選んだ場合のみ回答）20 件に切り詰めて登録したことを、利用者に、どう知らせますか。

応答の本文は、予約の配列のままにする要件（FR-09）です。

A) 登録後に、メッセージを表示する。backend が、応答のヘッダー（たとえば `X-Reservations-Truncated: true`）で、切り詰めたことを知らせ、frontend が、そのヘッダーを見て、メッセージを表示する（本文の形は変えない）

B) 登録の前に、フォームの上で警告する。終了日の入力から、生成される件数を、frontend で計算し、20 件を超えるときに、警告を表示する（送信すると、20 件分が登録される。件数の計算を、frontend にも持つため、backend の規則と、二重に持つことになる）

C) Other (please describe after [Answer]: tag below)

[Answer]:

## Question 10

（Question 8 で A を選んだ場合のみ回答）切り詰めて登録したとき、保存する繰り返しの終了日（`recurrence_until`）は、どうしますか。

たとえば、毎週で、終了日が 1 年後なのに、20 件で打ち切られた場合です。

A) 利用者が入力した終了日を、そのまま、すべての予約に保存する（実際に登録された最後の予約より、後の日付になる）

B) 実際に登録した最後の予約の日付に、切り詰めて保存する（保存された終了日と、登録された予約が、一致する）

C) Other (please describe after [Answer]: tag below)

[Answer]:
