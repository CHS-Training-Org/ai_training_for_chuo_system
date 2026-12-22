# Domain Entities: recurring-reservation

## Reservation（変更、テーブル `reservations`）

既存のフィールドは変更しない。次の 2 つを追加する。

| フィールド | 型 | カラム | 制約 | 備考 |
|---|---|---|---|---|
| `recurrenceType` | `RecurrenceType`（`@Enumerated(STRING)`） | `recurrence_type` | `VARCHAR(20) NOT NULL DEFAULT 'NONE'`、`CHECK`（`NONE` / `WEEKLY` / `MONTHLY`） | 繰り返しの種類。繰り返さない予約は `NONE` |
| `recurrenceUntil` | `LocalDate` | `recurrence_until` | `DATE`、NULL 可 | 繰り返しの終了日。`NONE` のときは null |

- **ファクトリ**: 既存の `create(...)` は、変更しない（繰り返しの設定は、`NONE` と null になる）。繰り返しの設定は、作成直後に `withRecurrence(type, until)` で付ける（`create(...).withRecurrence(...)`）。Application Design の Q4 は、オーバーロードだったが、引数が 9 個になり、Checkstyle の `ParameterNumber` の警告が出るため、実装の段階で、この形に変更した（2026-12-22）。
- **エンティティの定義**: `recurrenceType` のカラムに、`columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'NONE'"` を指定する。テストの H2 は、エンティティから DDL を生成する（`create-drop`）ため、デフォルト値が、H2 にも反映される。これにより、既存のテストと `scripts/seed.sql` の、`reservations` への INSERT（新しいカラムを列挙していない）が、そのまま動く（Q6）。
- **既存の制約**: `chk_reservations_status`、`chk_reservations_time`、`pk_`、`fk_`、インデックスは、変更しない。
- **時間帯の重複を防ぐ DB 制約**: 追加しない（既存どおり、アプリ層とリソース行の悲観ロックで担保する）。
- **`series_id` や別テーブル**: 追加しない（Q4）。

## RecurrenceType（新規、domain、列挙）

| 値 | 意味 |
|---|---|
| `NONE` | 繰り返さない（デフォルト） |
| `WEEKLY` | 毎週 |
| `MONTHLY` | 毎月 |

## ReservationPeriod（新規、record）

- **フィールド**: `LocalDateTime startAt`、`LocalDateTime endAt`
- **役割**: `RecurrenceScheduleGenerator` が返す、生成した 1 件の予約の時間帯。保存や重複判定は持たない。
- **配置**: `RecurrenceScheduleGenerator` の入れ子の record、または同じ `application` パッケージ。

## V002 マイグレーション

`backend/src/main/resources/db/migration/V002__add_reservation_recurrence.sql`

```sql
ALTER TABLE reservations ADD COLUMN recurrence_type VARCHAR(20) NOT NULL DEFAULT 'NONE';
ALTER TABLE reservations ADD COLUMN recurrence_until DATE;
ALTER TABLE reservations
    ADD CONSTRAINT chk_reservations_recurrence_type
    CHECK (recurrence_type IN ('NONE', 'WEEKLY', 'MONTHLY'));
```

- **既存データへの影響**: 既存の行は、`recurrence_type = 'NONE'`、`recurrence_until` は null になる。既存のデータは、変更されない。
- **命名**: 既存の規約（`chk_` + テーブル名）に合わせる。ヘッダーコメントは、V001 と同じ形式（H2 と PostgreSQL の両方で動く SQL のみを使う）にする。
- **番号**: `V002`。課題シートが、`resource-detail-info`、`resource-image-upload` との、番号の衝突に注意するよう定めている。並行着手がなければ、衝突しない。
- **検証**: H2 のテストでは、Flyway が無効のため、`V002` の SQL は実行されない。PostgreSQL で、実際に実行して確認する（Build and Test で実施）。本番は `ddl-auto: validate` のため、エンティティのカラムの名前・型・NULL 可否は、`V002` と一致させる。
- **追加しない制約**: 「`recurrence_type` が `NONE` でないとき、`recurrence_until` は必須」という CHECK は、追加しない（アプリ層で保証する。BR-07）。

## 関係

- `ReservationService` が、`RecurrenceScheduleGenerator` と `Reservation` を使う。
- `ReservationResponse` は変更しない（繰り返しの設定のフィールドは、応答に含めない。FR-09）。
- `ReservationRepository` は、変更しない（既存の `findByResource_IdAndStatusIn` を、`checkConflict` が使う）。
