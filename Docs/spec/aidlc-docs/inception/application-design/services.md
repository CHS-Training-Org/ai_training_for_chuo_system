# Services - usage-statistics

- **作成日時**: 2026-12-21T07:28:57Z

## StatisticsService（application 層、新規）

### 定義
- **責務**: 利用実績の集計ユースケースを担う。読み取り専用（`@Transactional(readOnly = true)`）
- **依存**: `ResourceRepository`、`ReservationRepository`（どちらも domain 層のインターフェース）
- **戻り値**: presentation の DTO `ResourceUsageResponse` のリスト（Q4 の回答 A。既存の `ResourceService` と同じ形）

### 処理の流れ（`resourceUsage(from, to)`）

1. **期間の検証**: `!from.isBefore(to)` なら `ValidationException`（→ 400 `VALIDATION_ERROR`）
2. **全リソースの取得**: `resourceRepository.findAll()`。無効なリソースも含む（FR-05）
3. **対象予約の取得**: `reservationRepository.findOverlappingByStatusFetch(APPROVED, from, to)`。重なりの判定は DB 側（Q1 の回答 A）
4. **集計**: 予約をリソース ID でまとめ、リソースごとに
   - `reservationCount` = 重なる予約の件数
   - `totalMinutes` = 各予約の `overlapMinutes(start, end, from, to)` の合計
5. **行の組み立て**: 手順 2 の全リソースについて行を作る。予約がなければ件数 0、分 0
6. **並び替え**: `totalMinutes` の降順、同じなら `resourceName` の昇順
7. 配列を返す

### 他の Service との関係
- `ResourceService.overlaps`（半開区間、隣接は重ならない）と同じ条件を JPQL で表す。`ResourceService` は呼ばない（依存を増やさない）
- 既存の Service は変更しない

## FE のデータ取得（Server Component と Server Action）

```text
URL ?from=&to=
   |
   v
page.tsx（Server）
   1. from と to が両方あればそれを使う。なければ currentMonthRangeTokyo(new Date())
   2. getResourceUsageAction(from, to)
   3. 成功: フォーム（初期値）、UsageCharts、一覧表を描く
      失敗（400 など）: エラーの文言を出し、フォームは残す
```

- 期間の変更は `StatisticsPeriodForm` が URL を変え、Next.js が `page.tsx` を描き直す（Q2 の回答 A）。Server Action をクライアントから直接は呼ばない
- 権限は二重にチェックする。FE は `AdminLayout`（403 画面）、BE は `@PreAuthorize`（403）
