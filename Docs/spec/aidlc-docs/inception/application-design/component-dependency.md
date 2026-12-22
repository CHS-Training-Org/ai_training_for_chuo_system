# Component Dependency: 繰り返し予約

## Dependency Matrix（backend）

行の部品が、列の部品に依存する（○）。新規または変更の部品を太字にしている。

| 依存元 \ 依存先 | RecurrenceType | RecurrenceScheduleGenerator | Reservation | ReservationRepository | ResourceRepository | ApprovalService | ResourceService.overlaps |
|---|---|---|---|---|---|---|---|
| **RecurrenceScheduleGenerator** | ○ | - | - | - | - | - | - |
| **Reservation** | ○ | - | - | - | - | - | - |
| **ReservationService** | ○ | ○ | ○ | ○ | ○ | ○ | ○ |
| **ReservationController** | ○ | - | - | - | - | - | - |

- `RecurrenceScheduleGenerator` は、`RecurrenceType` と、例外（`BusinessException`、`ErrorCode`）以外に依存しない（日付の計算だけ。データベースにも、他の Service にも依存せず、単体で検証できる）。例外への依存は、20 件の上限を超えたときに、422 `VALIDATION_ERROR` の例外を投げるため（Functional Design の決定）。
- `ReservationController` は、`ReservationService` と `CreateReservationRequest`（`RecurrenceType` を持つ）に依存する。

## Dependency Matrix（frontend）

| 依存元 \ 依存先 | RecurrenceFields | 入力スキーマ | createReservationAction | 応答のスキーマ |
|---|---|---|---|---|
| **ReservationForm** | ○ | ○ | ○ | - |
| **RecurrenceFields** | - | - | - | - |
| **createReservationAction** | - | ○ | - | ○ |

- `RecurrenceFields` は、フォームの制御オブジェクトを、Props で受け取るだけで、他の部品に依存しない。

## 全体の依存の向き

```mermaid
flowchart LR
    Form["ReservationForm"]
    Fields["RecurrenceFields"]
    Action["createReservationAction"]
    Ctrl["ReservationController"]
    Svc["ReservationService"]
    Gen["RecurrenceScheduleGenerator"]
    Ent["Reservation"]
    Mig["V002 マイグレーション"]
    Form --> Fields
    Form --> Action
    Action -->|"REST"| Ctrl
    Ctrl --> Svc
    Svc --> Gen
    Svc --> Ent
    Ent -.->|"カラムの定義を一致"| Mig
```

テキスト代替:
- frontend: `ReservationForm` が `RecurrenceFields` と `createReservationAction` を使う。
- backend: `ReservationController` が `ReservationService` を呼び、`ReservationService` が `RecurrenceScheduleGenerator` と `Reservation` を使う。
- `Reservation` のカラムの定義は、`V002` と一致させる（本番は `ddl-auto: validate`）。

## Communication Patterns

- **frontend から backend**: REST（`POST /api/reservations`、Bearer JWT）。リクエストに `recurrenceType`、`recurrenceUntil` を任意で含める。応答は、単一または配列。
- **backend の内部**: 同期の呼び出し。`ReservationService` の 1 トランザクションの中で、すべてが行われる。
- **日付の生成**: 純粋な関数呼び出し。副作用なし。

## Data Flow

1. 利用者が、予約申請フォームで、繰り返しの種類と終了日を入力して送信する。
2. `createReservationAction` が、`POST /api/reservations` を呼ぶ。
3. `ReservationController` が、繰り返しの種類で、`create` か `createRecurring` を呼ぶ。
4. `createRecurring` が、リソース行をロックし、`RecurrenceScheduleGenerator` で時間帯の一覧を作り、重複を判定して、予約を保存し、承認が必要なら承認ステップを作る。
5. 応答（単一または配列）が、frontend に返り、予約一覧に遷移する。
