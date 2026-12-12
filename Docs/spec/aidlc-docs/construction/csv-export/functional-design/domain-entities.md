# Domain Entities: csv-export

DB スキーマの変更はない。既存の `Reservation`（`resource`・`requester` を LAZY で持つ）を読み取るのみ。

## 新規の値オブジェクト
- `CsvFile`（record）: `fileName: String`、`content: byte[]`
- `ReservationStatusLabel`: `ReservationStatus` から日本語ラベルへの対応

## 読み取る列
`reservations.id / start_at / end_at / purpose / status`、`resources.name`、`users.name`

## 新規クエリ（ReservationRepository.findForReport）
```
SELECT r FROM Reservation r JOIN FETCH r.resource JOIN FETCH r.requester
WHERE (:fromAt IS NULL OR r.startAt >= :fromAt)
  AND (:toAt IS NULL OR r.startAt < :toAt)
  AND (:statuses が空 OR r.status IN :statuses)
ORDER BY r.startAt ASC, r.id ASC
```
注: `IN` に空コレクションや null を渡すと DB により挙動が違うため、ステータス未指定時は Service で全ステータスの集合を渡す（クエリに空判定を持ち込まない）。日時の null 判定は JPQL の型推論に注意し、Code Generation で H2 / PostgreSQL の両方で通ることをテストで確かめる。
