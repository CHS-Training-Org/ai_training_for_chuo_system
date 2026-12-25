# Component Methods - usage-statistics

- **作成日時**: 2026-12-21T07:28:57Z
- 業務ルールの詳細（切り詰めの計算、並び順）は要件 FR-04・FR-05 と「AI が置いた既定の判断」、US-03 の例に従う（Functional Design は SKIP）

## バックエンド

### BC-01 `StatisticsController`（`@RequestMapping("/api/statistics")`）

```java
@GetMapping("/resources")
@PreAuthorize("hasRole('ADMIN')")
public List<ResourceUsageResponse> resourceUsage(
    @RequestParam LocalDateTime from,
    @RequestParam LocalDateTime to)
```

- 入力: `from`・`to`（ISO の LocalDateTime、両方必須）
- 出力: `200` と `ResourceUsageResponse` の配列（ページングなし）
- 失敗: 欠落・型不正は Spring の例外 → 既存のハンドラで `400 VALIDATION_ERROR`。`from >= to` は Service の `ValidationException` → `400`。ADMIN 以外は `403 FORBIDDEN`

### BC-02 `StatisticsService`

```java
@Transactional(readOnly = true)
public List<ResourceUsageResponse> resourceUsage(LocalDateTime from, LocalDateTime to)
```

- `from` が `to` 以降なら `ValidationException` を投げる
- 全リソースと、期間と重なる APPROVED の予約を取り、リソースごとに件数と合計分数を集計して、並び替えた配列を返す

```java
static long overlapMinutes(
    LocalDateTime start, LocalDateTime end, LocalDateTime from, LocalDateTime to)
```

- 予約 `[start, end)` のうち期間 `[from, to)` に入る長さ（分）。`max(start, from)` から `min(end, to)` まで。単体テストで境界を確かめやすいよう、パッケージプライベートの static にする

### BC-03 `ResourceUsageResponse`（record）

```java
public record ResourceUsageResponse(
    UUID resourceId,
    String resourceName,
    ResourceCategory category,
    boolean isActive,
    long reservationCount,
    long totalMinutes) {}
```

- JSON のフィールド名は `isActive`（既存の `ResourceResponse` と同じ書き方にそろえる）

### BC-04 `ReservationRepository`（追加）

```java
@Query(
    "SELECT r FROM Reservation r JOIN FETCH r.resource"
        + " WHERE r.status = :status AND r.startAt < :to AND r.endAt > :from")
List<Reservation> findOverlappingByStatusFetch(
    @Param("status") ReservationStatus status,
    @Param("from") LocalDateTime from,
    @Param("to") LocalDateTime to);
```

- フィールド名 `startAt`・`endAt` は `Reservation` エンティティで確認済み
- 呼び出し側は `ReservationStatus.APPROVED` を渡す

## フロントエンド

### FC-05 `server/actions/statistics.ts`

```ts
export async function getResourceUsageAction(
  from: string,
  to: string,
): Promise<ResourceUsageResponse[]>
```

- `client.getArray("/statistics/resources", ResourceUsageResponseSchema, { from, to })`

### FC-06 `lib/types/api.ts`

```ts
export const ResourceUsageResponseSchema = z.object({
  resourceId: z.string(),
  resourceName: z.string(),
  category: ResourceCategorySchema,
  isActive: z.boolean(),
  reservationCount: z.number().int(),
  totalMinutes: z.number().int(),
});
export type ResourceUsageResponse = z.infer<typeof ResourceUsageResponseSchema>;
```

### FC-07 `lib/statistics.ts`（仮称）

```ts
/** now を含む Asia/Tokyo の月の範囲（当月 1 日 00:00〜翌月 1 日 00:00）を "YYYY-MM-DDTHH:mm" で返す */
export function currentMonthRangeTokyo(now: Date): { from: string; to: string }

/** 分を時間に直し、小数 1 桁の文字列で返す（例：90 → "1.5"） */
export function minutesToHours(minutes: number): string
```

- `currentMonthRangeTokyo` は `Intl.DateTimeFormat`（`timeZone: "Asia/Tokyo"`）で年と月を取り出して組み立てる。実行環境のタイムゾーンに依存しない
- 例：`now = 2026-11-30T16:00:00Z` → `{ from: "2026-12-01T00:00", to: "2027-01-01T00:00" }`（US-01 の 2）。12 月 → 翌年 1 月の繰り上がりもテストする

### FC-02 `StatisticsPeriodForm`

```ts
interface Props { defaultFrom: string; defaultTo: string }
export function StatisticsPeriodForm(props: Props): JSX.Element
```

- 送信時に `from < to` でなければ「開始は終了より前にしてください」等を表示し、遷移しない
- 正しければ `router.push("/admin/statistics?from=...&to=...")`

### FC-03 `UsageCharts`

```ts
interface Props { data: ResourceUsageResponse[] }
export function UsageCharts(props: Props): JSX.Element
```

- 件数のグラフ（`reservationCount`）と合計時間のグラフ（`totalMinutes / 60`）を描く。並び順は API の順のまま

### FC-08 `nav-items.ts`

- `ADMIN_ITEMS` に `{ label: "利用実績", href: "/admin/statistics" }` を追加する（関数のシグネチャは変えない）
