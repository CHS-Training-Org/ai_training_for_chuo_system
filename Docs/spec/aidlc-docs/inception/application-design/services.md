# Services

## ReportService（新規）
- **責務**: 予約の取得条件の解釈、行データへの変換、CSV 化の指揮
- **オーケストレーション**:
  1. `from` / `to` を日時範囲に変換（`from` は 00:00:00、`to` は 23:59:59 まで含める）
  2. `ReservationRepository.findForReport` で取得（JOIN FETCH で N+1 を避ける）
  3. 各予約を 7 列の行に変換（ステータスは日本語ラベル）
  4. `CsvWriter.write` で CSV 化し、UTF-8 の BOM を先頭に付けて `byte[]` にする
  5. ファイル名（`reservations_YYYYMMDD.csv`）とともに返す
- **認可**: Controller の `@PreAuthorize`。Service は認可を持たない（予約系の Service 内ロール判定とは異なる。理由は帳票全体が ADMIN 専用のため）
- **トランザクション**: `@Transactional(readOnly = true)`

## 既存サービスへの影響
- `ReservationService` は変更しない
