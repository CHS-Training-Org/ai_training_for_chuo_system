# Application Design: 繰り返し予約

`components.md`、`component-methods.md`、`services.md`、`component-dependency.md` を、1 つにまとめたもの。詳細は、各文書を参照する。

## 設計の決定（質問への回答）

| # | 論点 | 決定 |
|---|---|---|
| Q1 | 日付生成の部品の層 | application 層に、新しいクラス（`RecurrenceScheduleGenerator`）として置く |
| Q2 | 部品の形 | 状態を持たない、静的メソッドだけのクラス（`ResourceSpecifications` と同じ形） |
| Q3 | `ReservationService` の入口 | `create` は変更せず、`createRecurring`（リストを返す）を追加する。Controller が、繰り返しの種類で振り分ける |
| Q4 | `Reservation.create` | 既存の `create` は残し、繰り返しの設定を受け取る `create` を、オーバーロードで追加する |
| Q5 | `createReservationAction` の戻り値 | 単一または配列を、そのまま返す（zod の union で検証する） |
| Q6 | フォームの繰り返し入力欄 | 別のコンポーネント（`RecurrenceFields`）に切り出す |

## 部品一覧

| 部品 | 場所 | 新規 / 変更 | 役割 |
|---|---|---|---|
| `RecurrenceType` | backend domain | 新規 | 繰り返しの種類（`NONE` / `WEEKLY` / `MONTHLY`） |
| `RecurrenceScheduleGenerator` | backend application | 新規 | 日付の計算だけを行い、生成する時間帯の一覧を返す |
| `Reservation` | backend domain | 変更 | 繰り返しの設定のフィールドと、`create` のオーバーロード |
| `ReservationService` | backend application | 変更 | `createRecurring` の追加（既存の `create` は変更なし） |
| `ReservationController` | backend presentation | 変更 | 繰り返しの種類による振り分け |
| `CreateReservationRequest` | backend presentation | 変更 | 任意の `recurrenceType`、`recurrenceUntil` の追加 |
| `ReservationResponse` | backend presentation | 変更なし | 従来の形のまま。繰り返しのときは、この配列を返す |
| V002 マイグレーション | backend resources | 新規 | `reservations` に 2 カラムを追加する |
| `RecurrenceFields` | frontend | 新規 | 繰り返しの入力欄 |
| `ReservationForm` | frontend | 変更 | `RecurrenceFields` の組み込みと、繰り返しの検証、エラー表示 |
| 入力スキーマ | frontend `lib/schemas` | 変更 | `recurrenceType`、`recurrenceUntil` の追加 |
| `createReservationAction` | frontend | 変更 | 繰り返しの設定の送信。単一または配列を返す |
| 応答のスキーマ | frontend `lib/types` | 変更 | 単一または配列を受け付ける union の追加 |

## 変更しないもの

- `ReservationService.create`、`update`、`cancel`、`checkConflict`
- `ApprovalService.createInitialStep`（予約 1 件ごとに承認ステップを作る既存の仕組みを、そのまま使う）
- `ResourceService.overlaps`
- `ReservationResponse` の形

## Functional Design に持ち越す点

要件定義書で、「設計のステージで決める」とした点、またはこの段階では決めない詳細な業務ルールである。

1. 日付の生成規則（毎週の 7 日ごと、毎月の月末寄せと、最初の開始日を基準にした計算、終了日を含めること）。
2. 20 件の上限の判定を、どこで行うか（`RecurrenceScheduleGenerator`、または `ReservationService`）。→ Functional Design で、`RecurrenceScheduleGenerator` が上限を持ち、超えたら例外を投げると決定した。
3. 重複判定の順序（全件チェックしてから保存するか、1 件ずつか。生成した予約どうしの重複の扱い）。
4. 繰り返し設定の持ち方（要件では、すべての予約に、同じ設定を保存する。`series_id` や別テーブルを導入するかの判断）。
5. `ReservationController` の戻り値の具体的な型（単一と配列の両方を返す）。
6. 繰り返しの入力の検証（終了日の必須、開始日以降）を、リクエストの DTO、Service、フォームのどこで行うか。
7. `V002` の SQL（デフォルト値、CHECK 制約）と、エンティティのカラム定義の一致。
8. 例外の種類（上限超過、終了日の不正は、422 `VALIDATION_ERROR`）。
