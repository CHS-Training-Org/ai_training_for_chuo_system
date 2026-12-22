# Application Design 計画: 繰り返し予約

Application Design は、部品とその責務、インターフェース（メソッドの形）、依存関係を決めるステージです。日付の生成規則や、重複判定の順序といった詳細な業務ロジックは、次の Functional Design で決めます。

## 計画

- [x] Step 1: 文脈を把握する（要件定義書 FR-01〜15、NFR-01〜08、Reverse Engineering の成果物）
- [x] Step 2: この計画を作成する
- [x] Step 3: 質問に回答してもらう（下記 6 問）
- [x] Step 4: 回答に曖昧さがないかを分析する
- [x] Step 5: `components.md` を作成する（部品の定義と責務）
- [x] Step 6: `component-methods.md` を作成する（メソッドの形。詳細な規則は Functional Design）
- [x] Step 7: `services.md` を作成する（Service の責務と連携）
- [x] Step 8: `component-dependency.md` を作成する（依存関係とデータの流れ）
- [x] Step 9: `application-design.md` に、上記をまとめる
- [x] Step 10: 設計の完全性と一貫性を確認する
- [x] Step 11: 完了メッセージを提示し、承認を得る

## 現状の把握（質問の前提）

- 予約の申請は、`ReservationController` から `ReservationService.create` へ流れ、1 件の予約を保存する。`Reservation.create(...)` の呼び出しは、`ReservationService` の 1 か所だけ。
- 重複判定は `ReservationService.checkConflict`（private）にある。
- frontend は、`ReservationForm` から `createReservationAction` を呼び、応答は単一の予約を前提にしている。
- 要件で決まっていること: 繰り返しの日付生成は、他の処理から切り離して、単体で検証できる形にする（NFR-06）。応答は、「繰り返さない」のときは単一、繰り返しのときは配列（FR-09）。

## 質問

## Question 1

繰り返しの日付を生成する部品は、どの層に置きますか。

A) application 層に、新しいクラスとして置く（業務ルールを持つ Service の近くに置く）

B) domain 層に、新しいクラスとして置く（日付の計算だけを行う部品として、`ResourceSpecifications` のように、Entity や Repository の近くに置く）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

日付を生成する部品の形は、どうしますか。

A) 状態を持たない、静的なメソッドだけのクラスにする（Spring のコンポーネントにせず、`ResourceSpecifications` と同じ形。単体テストで、そのまま呼べる）

B) Spring のコンポーネント（`@Component`）にして、`ReservationService` に注入する（モックに差し替えられる）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

`ReservationService` の予約申請の入口は、どうしますか。応答は、「繰り返さない」のとき単一、繰り返しのとき配列です（FR-09）。

A) 既存の `create` を拡張し、戻り値を、予約のリスト（`List<ReservationResponse>`）に変える。Controller が、繰り返さないとき（1 件）は先頭の要素を単一として返し、繰り返しのときはリストを返す

B) 既存の `create`（単一を返す）は、そのまま残し、新しく `createRecurring`（リストを返す）を追加する。Controller が、繰り返しの種類を見て、どちらを呼ぶかを振り分ける

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 4

`Reservation.create(...)` に、繰り返しの設定（種類と終了日）を渡す方法は、どうしますか。

呼び出しは、現状、`ReservationService` の 1 か所だけです。

A) 既存の `create` に、引数（`recurrenceType`、`recurrenceUntil`）を追加する（呼び出し元を、すべて修正する）

B) 既存の `create` は、そのまま残し、繰り返しの設定を受け取る `create` を、オーバーロードで追加する（既存の呼び出しは、変えずに済む）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 5

frontend の `createReservationAction` の戻り値は、どうしますか。応答は、単一または配列です。

A) 単一または配列を、そのまま返す（zod の union で検証し、呼び出し側が、どちらかを判別する）

B) 常に配列に正規化して返す（単一の応答は、1 件の配列にして返す。呼び出し側は、配列だけを扱う）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

予約申請フォームの、繰り返し入力欄（繰り返しの種類の選択と、終了日の入力）は、どう構成しますか。

A) `ReservationForm` に、直接、フィールドを追加する（既存のフォームの構成を変えない）

B) 繰り返しの入力欄を、別のコンポーネント（たとえば `RecurrenceFields`）に切り出し、`ReservationForm` から使う（フォームが大きくなりすぎるのを避ける）

C) Other (please describe after [Answer]: tag below)

[Answer]: B
