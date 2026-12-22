# Services: 繰り返し予約

## ReservationService（変更）

- **責務**: 予約のユースケースを担う。繰り返しの一括作成を、新しい `createRecurring` として、既存の `create` と並べて持つ（Q3）。
- **変更しないもの**: `create`（1 件の予約）、`update`、`cancel`、`get`、`list`、`checkConflict` の既存の呼び出し。
- **新しい部品との関係**: 日付の生成は、`RecurrenceScheduleGenerator`（静的メソッド）に任せる。保存は `ReservationRepository`、承認ステップの作成は `ApprovalService`、リソース行のロックは `ResourceRepository` に任せる（いずれも既存）。

## createRecurring の連携（概要）

詳細な規則（上限の判定、重複判定の順序、生成した予約どうしの重複）は、Functional Design で決める。ここでは、連携の順序だけを示す。

```mermaid
sequenceDiagram
    participant C as ReservationController
    participant S as ReservationService
    participant R as ResourceRepository
    participant G as RecurrenceScheduleGenerator
    participant V as ReservationRepository
    participant P as ApprovalService
    C->>S: createRecurring req requester
    S->>R: findByIdForUpdate リソース行をロック
    S->>G: generate type startAt endAt until
    G-->>S: 時間帯の一覧
    S->>S: 重複の判定 1 件でも重複なら例外
    S->>V: save 予約を生成した件数分
    S->>P: createInitialStep 承認が必要なとき 1 件ごと
    S-->>C: ReservationResponse の一覧
```

- 全体が、`ReservationService` のクラスレベルの `@Transactional` による 1 つのトランザクションで、途中で例外が出れば、全件がロールバックされる（NFR-02）。
- 同一リソースへの並行申請は、リソース行の悲観ロックで直列化される（NFR-03）。

## ReservationController のオーケストレーション

- リクエストの `recurrenceType` が、未指定または `NONE` のときは `create`、`WEEKLY` / `MONTHLY` のときは `createRecurring` を呼ぶ。
- 応答のステータスは、どちらも `201 Created`（FR-09）。

## 変更しない Service

- `ApprovalService`: 予約 1 件ごとに承認ステップを作る既存の `createInitialStep` を、そのまま使う（FR-08）。
- `ResourceService`: 時間帯の重複判定 `overlaps` を、そのまま使う。

## frontend の連携

- `ReservationForm` が、`createReservationAction` を呼ぶ。Server Action が、`POST /api/reservations` を呼び、応答（単一または配列）を、union のスキーマで検証して、そのまま返す。
- 成功後の遷移（予約一覧へ）は、既存のまま。応答の形に依存しない。
