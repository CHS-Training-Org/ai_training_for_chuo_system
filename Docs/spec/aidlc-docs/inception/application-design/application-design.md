# Application Design - usage-statistics（まとめ）

- **作成日時**: 2026-12-21T07:28:57Z
- **詳細**: [components.md](components.md)、[component-methods.md](component-methods.md)、[services.md](services.md)、[component-dependency.md](component-dependency.md)

## 設計判断（application-design-plan.md の回答）

| 質問 | 決定 |
|---|---|
| Q1 予約の取得 | `ReservationRepository` に、APPROVED と重なり条件（`startAt < :to AND endAt > :from`）を WHERE に書いた JPQL を追加する。切り詰めと合計は Java（Service） |
| Q2 再取得 | 期間を URL のクエリ `?from=&to=` に載せ、Server Component が読み直す（STEP-04 の `/resources` と同じ形） |
| Q3 グラフ | 棒グラフを 2 つ並べる（件数、合計時間）。下に一覧表 |
| Q4 Service の戻り値 | 既存の `ResourceService` に合わせ、presentation の DTO（`ResourceUsageResponse`）を直接返す |

## コンポーネントの一覧

- **BE（新規）**: `StatisticsController`（`GET /api/statistics/resources`、ADMIN 限定）、`StatisticsService`（検証・集計・並び替え）、`ResourceUsageResponse`（record）
- **BE（変更）**: `ReservationRepository` に `findOverlappingByStatusFetch` を追加
- **FE（新規）**: `admin/statistics/page.tsx`、`StatisticsPeriodForm`、`UsageCharts`（recharts）、`server/actions/statistics.ts`、`lib/statistics.ts`（当月の計算・時間の換算）
- **FE（変更）**: `lib/types/api.ts`（スキーマ追加）、`nav-items.ts`（「利用実績」）、`package.json`（`recharts`）

## 検証の置き場所

| 検証 | 場所 | 結果 |
|---|---|---|
| `from`・`to` の欠落、型不正 | Spring（必須の `@RequestParam`）→ 既存の `GlobalExceptionHandler` | 400 `VALIDATION_ERROR` |
| `from >= to`（API） | `StatisticsService` → `ValidationException` | 400 `VALIDATION_ERROR` |
| `from >= to`（画面） | `StatisticsPeriodForm` | メッセージを出し、遷移しない |
| ADMIN 以外（API） | `@PreAuthorize` | 403 `FORBIDDEN` |
| ADMIN 以外（画面） | `AdminLayout` | 403 画面 |

## 要件・ストーリーとの対応

| 要件 | ストーリー | 担うコンポーネント |
|---|---|---|
| FR-01 | US-01 | BC-01、BC-02、BC-03 |
| FR-02 | US-02 | BC-01、BC-02、FC-02 |
| FR-03 | US-04 | BC-01、FC-09 |
| FR-04 | US-03 | BC-02、BC-04 |
| FR-05 | US-03 | BC-02、BC-05、FC-04 |
| FR-06 | US-01 | FC-01、FC-03 |
| FR-07 | US-03 | FC-03、FC-04、FC-07 |
| FR-08 | US-01、US-02 | FC-01、FC-02、FC-07 |
| FR-09 | US-01、US-04 | FC-08 |
| FR-10 | - | BC-01（Springdoc が自動で載せる） |
| FR-11 | - | 仕様書の更新（Code Generation の最初のステップ） |

## 確認したこと（完全性と一貫性）

- すべての FR に担うコンポーネントがある
- 依存の向きは presentation → application → domain で、domain は他に依存しない（Service が DTO を返す点は既存と同じ形）
- DB スキーマは変えない。JPQL は H2 と PostgreSQL の両方で通る構文だけを使う
- 当月の計算は `now` を引数で受ける純関数にし、Asia/Tokyo の境界（UTC 2026-11-30T16:00Z）と年の繰り上がりをテストできる
