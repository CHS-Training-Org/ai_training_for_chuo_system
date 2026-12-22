# Business Logic Model: recurring-reservation

要件定義書（FR-01〜15）、Application Design、Functional Design の回答に基づく。

## 決定事項（Functional Design の回答）

| # | 論点 | 決定 |
|---|---|---|
| Q1 | 20 件の上限の判定 | `RecurrenceScheduleGenerator` が上限（20 件）を持ち、超えたら例外を投げる。21 件目に達した時点で、生成を打ち切る |
| Q2 | 重複判定の順序 | 全件チェックしてから保存する（生成した全時間帯を、既存の予約と比較し、さらに生成した時間帯どうしも比較して、1 件も重複がなければ、全件を保存する） |
| Q3 | 既存予約との重複判定 | 既存の `checkConflict` を、生成した時間帯ごとに呼ぶ（最大 20 回） |
| Q4 | 繰り返し設定の持ち方 | `series_id` や別テーブルは、追加しない。すべての予約に、同じ `recurrence_type` と `recurrence_until` を保存する |
| Q5 | Controller の戻り値の型 | `Object`（`@ResponseStatus(CREATED)` のまま） |
| Q6 | `V002` の `recurrence_type` | `NOT NULL DEFAULT 'NONE'` と `CHECK`。エンティティにも、同じデフォルトを設定する |
| Q7 | 成功後の画面 | 繰り返し予約のときは、予約一覧に遷移し、「N 件の予約を作成しました」を表示する |
| Q8 | 20 件を超える場合 | 元の要件のまま。予約を 1 件も作らず、422 `VALIDATION_ERROR` を返し、フォームにメッセージを表示する |

## 全体の流れ

```mermaid
sequenceDiagram
    participant F as ReservationForm
    participant A as createReservationAction
    participant C as ReservationController
    participant S as ReservationService
    participant R as ResourceRepository
    participant G as RecurrenceScheduleGenerator
    participant V as ReservationRepository
    participant P as ApprovalService
    F->>A: 入力 recurrenceType recurrenceUntil を含む
    A->>C: POST /api/reservations
    C->>C: recurrenceType が未指定または NONE か
    alt 繰り返さない
        C->>S: create 既存のまま
        S-->>C: ReservationResponse 1 件
        C-->>A: 201 単一のオブジェクト
    else WEEKLY または MONTHLY
        C->>S: createRecurring
        S->>R: findByIdForUpdate リソース行をロック
        S->>S: 日時と繰り返しの設定を検証
        S->>G: generate type startAt endAt until
        G-->>S: 時間帯の一覧 20 件を超えたら例外
        S->>S: 生成した時間帯どうしの重複を判定
        S->>V: 時間帯ごとに checkConflict
        S->>V: save 全件
        S->>P: createInitialStep 承認が必要なとき 1 件ごと
        S-->>C: ReservationResponse の一覧
        C-->>A: 201 配列
    end
    A-->>F: 単一または配列
```

## Controller の処理

1. `recurrenceType` が未指定（null）または `NONE` のとき、従来どおり `create` を呼ぶ。このとき `recurrenceUntil` は無視する（要件の前提 3）。
2. `recurrenceType` が `WEEKLY` または `MONTHLY` のとき、`createRecurring` を呼ぶ。
3. 戻り値は `Object`。`create` の戻り値（単一）か、`createRecurring` の戻り値（リスト）を、そのまま返す。どちらも `201 Created`。

## createRecurring の処理（順序）

全体が 1 トランザクション（クラスレベルの `@Transactional`）。途中で例外が出れば、全件がロールバックされる。

1. **リソースの取得とロック**: `findByIdForUpdate`。存在しなければ 404（既存の `create` と同じ）。
2. **日時の整合性**: `endAt` が `startAt` より後でなければ、422 `VALIDATION_ERROR`（既存の `create` と同じ）。
3. **繰り返しの設定の検証**: `recurrenceUntil` が null なら 422 `VALIDATION_ERROR`。`recurrenceUntil` が開始日時の日付より前なら、422 `VALIDATION_ERROR`。
4. **時間帯の生成**: `RecurrenceScheduleGenerator.generate(...)`。20 件を超えたら、例外（422 `VALIDATION_ERROR`）。
5. **生成した時間帯どうしの重複判定**: 時間帯の全組み合わせを、`ResourceService.overlaps` で比較する。1 組でも重複すれば、409 `RESERVATION_CONFLICT`。
6. **既存予約との重複判定**: 生成した時間帯ごとに、既存の `checkConflict(resourceId, null, startAt, endAt)` を呼ぶ。重複すれば、409 `RESERVATION_CONFLICT`。
7. **ステータスの決定**: 既存と同じ（`requires_approval` が真なら `PENDING`、偽なら `APPROVED`）。すべての予約に、同じステータス。
8. **保存**: 生成した時間帯ごとに、`Reservation.create(...)`（繰り返しの設定つき）して `save`。
9. **承認ステップ**: `requires_approval` が真なら、保存した予約の 1 件ごとに、`createInitialStep`（承認者が不在なら 422 `APPROVER_NOT_AVAILABLE`。全件ロールバック）。
10. **応答**: 保存した予約を、開始日時の昇順で、`ReservationResponse` のリストにして返す。

手順 5 と 6 は、保存（手順 8）より前に、すべて終える（Q2: 全件チェックしてから保存する）。そのため、保存した予約が、次の重複判定に影響することがない。

## 日付の生成（RecurrenceScheduleGenerator.generate）

- **入力**: 種類（`WEEKLY` / `MONTHLY`）、最初の予約の開始日時と終了日時、終了日（日付）
- **出力**: 時間帯の一覧（開始日時の昇順、最初の予約を含む）
- **処理**
  1. 最初の予約の所要時間（`Duration.between(startAt, endAt)`）を求める。
  2. k = 0, 1, 2, ... について、k 番目の開始日時を求める。`WEEKLY` は `startAt.plusWeeks(k)`、`MONTHLY` は `startAt.plusMonths(k)`。`plusMonths` は、毎回、最初の開始日時を基準に計算し、その月に同じ日がなければ、その月の末日に寄せる（1 月 31 日なら、2 月は 28 日または 29 日、3 月は 31 日、4 月は 30 日）。
  3. k 番目の開始日時の日付が、終了日より後になったら、打ち切る（終了日の当日は含める）。
  4. k 番目の終了日時は、k 番目の開始日時に、所要時間を足した時刻とする。
  5. 生成した件数が 20 件を超える（21 件目に達する）時点で、生成を打ち切り、例外を投げる（422 `VALIDATION_ERROR`）。全件を生成してから数えない。
- **状態を持たない**: データベースにも、他の部品にも依存しない（`RecurrenceType` 以外）。

## 応答の形

- 繰り返さない: 従来どおり、`ReservationResponse` の単一のオブジェクト（`201 Created`）。
- 繰り返し: `ReservationResponse` の配列（開始日時の昇順、`201 Created`）。要素の形は、従来と同じで、フィールドの追加はない。

## エラーの対応表

| 状況 | HTTP | `code` |
|---|---|---|
| `endAt` が `startAt` 以前 | 422 | `VALIDATION_ERROR` |
| 繰り返しなのに、`recurrenceUntil` が未指定 | 422 | `VALIDATION_ERROR` |
| `recurrenceUntil` が、開始日時の日付より前 | 422 | `VALIDATION_ERROR` |
| 生成が 20 件を超える | 422 | `VALIDATION_ERROR` |
| 生成した時間帯どうしが重複 | 409 | `RESERVATION_CONFLICT` |
| 既存予約との重複 | 409 | `RESERVATION_CONFLICT` |
| 承認が必要で、承認者が不在 | 422 | `APPROVER_NOT_AVAILABLE` |
| リソースが存在しない | 404 | `NOT_FOUND` |
| Bean Validation の違反（必須の欠落など） | 400 | `VALIDATION_ERROR` |

## 20 件を超えたときのメッセージ

- 例外のメッセージ（フォームに表示される）: 「一括で登録できるのは 20 件までです。指定された終了日では 20 件を超えるため、登録できません。終了日を見直してください。」
- 予約は、1 件も作られない（要件 FR-05）。
