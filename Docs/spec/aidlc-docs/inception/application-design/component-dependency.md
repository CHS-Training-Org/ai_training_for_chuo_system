# Component Dependency - usage-statistics

- **作成日時**: 2026-12-21T07:28:57Z

## 依存関係の表（行が列に依存する）

| 依存元 \ 依存先 | Controller | Service | DTO | ReservationRepo | ResourceRepo | ExceptionHandler |
|---|---|---|---|---|---|---|
| StatisticsController | - | 呼ぶ | 返す | | | 例外を委ねる |
| StatisticsService | | - | 作る | 呼ぶ | 呼ぶ | |
| ResourceUsageResponse | | | - | | | |

| 依存元 \ 依存先 | page.tsx | PeriodForm | UsageCharts | statistics.ts（Action） | lib/statistics.ts | types/api.ts |
|---|---|---|---|---|---|---|
| page.tsx | - | 描く | 描く | 呼ぶ | 呼ぶ | 型を使う |
| StatisticsPeriodForm | | - | | | | |
| UsageCharts | | | - | | 呼ぶ（時間の換算） | 型を使う |
| statistics.ts（Action） | | | | - | | スキーマを使う |

- 依存の向きは既存どおり presentation → application → domain。domain は他の層に依存しない
- `StatisticsService` が presentation の DTO を返す点は、既存の `ResourceService` と同じ例外的な形（Q4 の回答 A）

## 通信の形

| 区間 | 方式 |
|---|---|
| ブラウザ → `page.tsx` | URL のクエリ `?from=&to=`（フォームの送信で遷移） |
| `page.tsx` → Spring Boot | Server Action の中で `createApiClient(getAccessToken)` が Bearer トークン付きで `GET /api/statistics/resources?from=&to=` |
| Controller → Service → Repository | 同期のメソッド呼び出し |
| Repository → DB | JPQL（H2 の PostgreSQL モードでも動く構文のみ） |

## データの流れ

```text
[ADMIN のブラウザ]
   | 1. /admin/statistics を開く、または期間を送信する
   v
[AdminLayout] -- ADMIN 以外 --> 403 画面
   | ADMIN
   v
[page.tsx (Server)] -- 2. from/to を決める（なければ当月, Asia/Tokyo）
   | 3. getResourceUsageAction(from, to)
   v
[server/actions/statistics.ts] -- 4. GET /api/statistics/resources (Bearer)
   v
[StatisticsController] -- ADMIN 以外 --> 403 / 欠落・型不正 --> 400
   | 5. resourceUsage(from, to)
   v
[StatisticsService] -- from >= to --> 400
   | 6. findAll() と findOverlappingByStatusFetch(APPROVED, from, to)
   v
[ResourceRepository] [ReservationRepository] --> [PostgreSQL / H2]
   | 7. 集計・並び替えた配列
   v
[page.tsx] -- 8. Zod で検証済みのデータ --> [StatisticsPeriodForm] [UsageCharts] [一覧表]
```
