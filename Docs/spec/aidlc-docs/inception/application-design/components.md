# Components - usage-statistics

- **作成日時**: 2026-12-21T07:28:57Z
- **根拠**: `requirements/requirements.md`（FR-01〜FR-11）、`user-stories/stories.md`（US-01〜US-04）、`plans/application-design-plan.md` の回答（Q1〜Q4）

## バックエンド（Spring Boot、4 層）

| ID | コンポーネント | 層 | 新規／変更 | 責務 |
|---|---|---|---|---|
| BC-01 | `StatisticsController` | presentation | 新規 | `GET /api/statistics/resources` を受ける。ADMIN 以外を `@PreAuthorize("hasRole('ADMIN')")` で 403 にする。`from`・`to` を必須の `@RequestParam`（`LocalDateTime`）で受け、Service に渡す。OpenAPI（Springdoc）に載る |
| BC-02 | `StatisticsService` | application | 新規 | 期間の検証（`from >= to` で `ValidationException`）、全リソースと対象予約の取得、リソースごとの件数と合計分数（期間内に切り詰め）の集計、並び替え。集計ロジックはここに置く（NFR：4 層） |
| BC-03 | `ResourceUsageResponse` | presentation/dto | 新規 | レスポンス 1 行分の record。`resourceId`・`resourceName`・`category`・`isActive`・`reservationCount`・`totalMinutes` |
| BC-04 | `ReservationRepository` | domain | 変更 | 期間と重なる APPROVED の予約を取る JPQL を 1 本追加する（Q1 の回答 A）。`resource` を JOIN FETCH する |
| BC-05 | `ResourceRepository` | domain | 変更なし | 既存の `findAll(Sort)` で全リソース（無効を含む）を取る |
| BC-06 | `GlobalExceptionHandler` | presentation | 変更なし | 既存の処理で 400（必須パラメータ不足・型変換失敗・`ValidationException`）と 403（`AccessDeniedException`）を返す |

## フロントエンド（Next.js App Router）

| ID | コンポーネント | 種別 | 新規／変更 | 責務 |
|---|---|---|---|---|
| FC-01 | `app/(authenticated)/admin/statistics/page.tsx` | Server Component | 新規 | URL の `from`・`to` を読む（Q2 の回答 A）。両方そろっていなければ当月（Asia/Tokyo）を使う。Server Action で集計を取り、フォーム・グラフ・一覧表に渡す。API エラー（400）のときはエラーの文言を出す |
| FC-02 | `StatisticsPeriodForm.tsx` | Client Component | 新規 | 開始・終了の `datetime-local` 入力。送信時に `from < to` を確かめ、正しくなければメッセージを出して URL を変えない（US-02 の 2）。正しければ `?from=&to=` に遷移する |
| FC-03 | `UsageCharts.tsx` | Client Component | 新規 | recharts で棒グラフを 2 つ並べる（件数のグラフ、合計時間のグラフ。Q3 の回答 A）。時間は `totalMinutes / 60` を小数 1 桁で表示 |
| FC-04 | 一覧表（`page.tsx` 内） | Server Component | 新規 | リソース名・件数・合計時間・状態（有効／無効）の表。全行が 0 件なら「承認済みの予約はありません」を出す |
| FC-05 | `server/actions/statistics.ts` | Server Action | 新規 | `getResourceUsageAction(from, to)`。`createApiClient(...).getArray` で取得し、Zod で検証する |
| FC-06 | `lib/types/api.ts` | 型・Zod | 変更 | `ResourceUsageResponseSchema` と型を追加する |
| FC-07 | `lib/statistics.ts`（仮称） | 純関数 | 新規 | 当月の範囲（Asia/Tokyo）の計算と、分を時間（小数 1 桁）に直す関数。`now` を引数で受け、テストで時刻を固定できるようにする |
| FC-08 | `components/layout/nav-items.ts` | 純関数 | 変更 | `ADMIN_ITEMS` に「利用実績」（`/admin/statistics`）を追加する |
| FC-09 | `admin/layout.tsx`（`AdminLayout`） | Server Component | 変更なし | ADMIN 以外に 403 画面を出す（US-04） |

## 追加する依存

- `recharts`（`frontend/package.json`）。React 19 に対応した版を入れる。jsdom では `ResponsiveContainer` の幅が 0 になるため、FE のテストでは幅と高さを固定するか、グラフの中身ではなくデータの受け渡しと一覧表を確かめる
