# Domain Entities（csv-export）

DB スキーマの変更なし（Flyway の追加なし）。`Reservation` と `ReservationStatus` は変更しない。

## 既存の利用

- `Reservation`（`id`, `resource`, `requester`, `startAt`, `endAt`, `purpose`, `status` …）：読み取りのみ。
- `ReservationStatus`：`DRAFT | PENDING | APPROVED | REJECTED | CANCELLED`。

## 新規の型

### `ReservationReportCriteria`（application、record）
| フィールド | 型 | 説明 |
|---|---|---|
| `fromAt` | `LocalDateTime` | 含む。省略時は 1970-01-01T00:00 |
| `toBefore` | `LocalDateTime` | 含まない。省略時は 9999-01-01T00:00 |
| `statuses` | `Set<ReservationStatus>` | 空にならない。省略時は DRAFT 以外 |

- ファクトリ: `static ReservationReportCriteria of(LocalDate from, LocalDate to, Collection<ReservationStatus> statuses)`。`from > to` で `ValidationException`。

### `ReservationCsvRow`（application、record）
`String id`・`String resourceName`・`String requesterName`・`LocalDateTime startAt`・`LocalDateTime endAt`・`String purpose`・`ReservationStatus status`

- `Reservation` から変換するファクトリ `from(Reservation)`。トランザクション内で呼ぶ（LAZY 関連の `getName()` を読むため）。

### `ReservationCsvFormatter`（application、状態なし）
- `String header()`（BR-4.2 の 1 行、改行込み）
- `String row(ReservationCsvRow row)`（改行込み）
- `static String sanitize(String value)`（BR-5）
- `static String escape(String value)`（BR-4.4）
- `static String statusLabel(ReservationStatus status)`

### `ReservationRepository`（domain、既存に追加）
```java
@Query("SELECT r FROM Reservation r JOIN FETCH r.resource JOIN FETCH r.requester "
     + "WHERE r.startAt >= :fromAt AND r.startAt < :toBefore AND r.status IN :statuses "
     + "ORDER BY r.startAt ASC, r.id ASC")
Slice<Reservation> findForReport(
    @Param("fromAt") LocalDateTime fromAt,
    @Param("toBefore") LocalDateTime toBefore,
    @Param("statuses") Collection<ReservationStatus> statuses,
    Pageable pageable);
```
- `JOIN FETCH` は `ManyToOne` のみで、コレクションの fetch はないため、ページングはデータベース側で行われる（メモリ内ページングの警告は出ない）。

## 関係

```mermaid
flowchart LR
    RC["ReportController"] --> RS["ReservationReportService"]
    RC --> CR["ReservationReportCriteria"]
    RS --> RR["ReservationRepository"]
    RS --> CF["ReservationCsvFormatter"]
    RS --> ROW["ReservationCsvRow"]
    RR --> R["Reservation"]
```
