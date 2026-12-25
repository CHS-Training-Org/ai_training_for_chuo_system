# Code Generation Summary - usage-statistics

- **作成日時**: 2026-12-21T08:19:14Z
- **計画**: `Docs/spec/aidlc-docs/construction/plans/usage-statistics-code-generation-plan.md`（Step 1〜21 完了、Step 22 のコミットは承認後）
- **Issue**: #28

## 仕様書（Step 1）

| 区分 | ファイル | 内容 |
|---|---|---|
| 変更 | `docs-next/docs/spec/api-spec.md` | エンドポイント一覧に §統計、`GET /api/statistics/resources` の節（集計ルール、レスポンス、エラー、秒を省略した形も受け付ける旨） |
| 変更 | `docs-next/docs/spec/screen-spec.md` | 画面一覧 12 番 `/admin/statistics`、サイドナビ「利用実績」、§統計 の UI 要素とバリデーション、description を全 12 画面に |
| 変更 | `docs-next/docs/spec/requirements.md` | 主要ユースケース一覧の前文と UC-10、§統計 の STAT-01〜STAT-05、API 権限マトリクス、画面アクセス権限、「重複予約チェック仕様」に `#reservation-overlap` |
| 変更 | `docs-next/docs/spec/index.md` | 画面仕様書の説明を全 12 画面に |
| 変更 | `docs-next/static/diagrams/spec/screen-spec-navigation.drawio` | `/admin/statistics` のノードと矢印 |

## バックエンド（Step 2〜8）

| 区分 | ファイル | 内容 |
|---|---|---|
| 変更 | `backend/src/main/java/com/example/bookflow/domain/ReservationRepository.java` | `findOverlappingByStatusFetch(status, from, to)`（JPQL、resource を JOIN FETCH） |
| 新規 | `backend/src/main/java/com/example/bookflow/presentation/dto/ResourceUsageResponse.java` | レスポンスの record |
| 新規 | `backend/src/main/java/com/example/bookflow/application/StatisticsService.java` | 期間の検証、集計、切り詰め（`overlapMinutes`）、並び替え |
| 新規 | `backend/src/main/java/com/example/bookflow/presentation/StatisticsController.java` | `GET /api/statistics/resources`（ADMIN） |
| 新規 | `backend/src/test/java/com/example/bookflow/application/StatisticsServiceTest.java` | 10 件（切り詰め 5、集計・0 件と無効・並び順・期間の検証 5） |
| 新規 | `backend/src/test/java/com/example/bookflow/domain/ReservationRepositoryStatisticsTest.java` | 5 件（重なり、隣接の除外、ステータスの除外、JOIN FETCH） |
| 新規 | `backend/src/test/java/com/example/bookflow/presentation/StatisticsControllerTest.java` | 13 件（200、秒なしで 200、並び順、403 × 2、400 × 7（欠落 3、不正な日時 2、`from == to`、`from > to`）、OpenAPI） |

## フロントエンド（Step 9〜19）

| 区分 | ファイル | 内容 |
|---|---|---|
| 変更 | `frontend/package.json`、`frontend/pnpm-lock.yaml` | `recharts@^3.11.3`（React 19 対応。`pnpm peers check` で問題なし） |
| 変更 | `frontend/src/lib/types/api.ts` | `ResourceUsageResponseSchema` と型 |
| 新規 | `frontend/src/server/actions/statistics.ts` | `getResourceUsageAction(from, to)` |
| 新規 | `frontend/src/lib/statistics.ts` | `currentMonthRangeTokyo(now)`、`minutesToHours(minutes)` |
| 新規 | `frontend/src/app/(authenticated)/admin/statistics/page.tsx` | URL の期間または当月で取得、400 はメッセージ表示 |
| 新規 | `frontend/src/app/(authenticated)/admin/statistics/StatisticsPeriodForm.tsx` | 期間の入力、`from < to` の確認、URL への反映 |
| 新規 | `frontend/src/app/(authenticated)/admin/statistics/UsageCharts.tsx` | recharts の横向き棒グラフ 2 つ（件数、合計時間）。棒の色は `:root` の `var(--primary)`（`--color-primary` は `@theme inline` 内のため実行時の変数として出ない） |
| 新規 | `frontend/src/app/(authenticated)/admin/statistics/UsageTable.tsx` | 一覧表、予約なしのメッセージ |
| 変更 | `frontend/src/components/layout/nav-items.ts` | ADMIN に「利用実績」 |
| 新規 | `frontend/tests/unit/lib/statistics.test.ts` | 5 件（Asia/Tokyo の境界、年の繰り上がり、時間の換算） |
| 新規 | `frontend/tests/unit/server/actions/statistics.test.ts` | 3 件（クエリ、Zod、400） |
| 新規 | `frontend/tests/unit/app/admin/statistics/StatisticsPeriodForm.test.tsx` | 5 件（初期値、遷移、`from > to`、`from == to`、空欄） |
| 新規 | `frontend/tests/unit/app/admin/statistics/UsageTable.test.tsx` | 5 件（表示、無効、メッセージの有無、グラフ 2 つ） |
| 変更 | `frontend/tests/unit/layout/nav-items.test.ts` | `/admin/statistics` を ADMIN 専用の一覧に追加、ラベルの確認 1 件 |

## 検証結果（Step 20）

| コマンド | 結果 |
|---|---|
| `./gradlew spotlessApply checkstyleMain test` | 成功。テスト 179 件、失敗 0。Checkstyle の警告 2 件は既存（`ReservationRepository` の派生クエリ名 `findByResource_IdAndStatusIn`・`findByResource_IdInAndStatusIn`。import 追加で行番号が 33・45 にずれた） |
| `pnpm lint` | 成功（指摘なし） |
| `pnpm format` / `pnpm format:check` | 成功 |
| `pnpm test` | 成功。15 ファイル、111 件 |
| `pnpm build` | 成功。`/admin/statistics` の First Load JS は 243 kB（recharts を含む。このページだけで読み込まれる） |
| `bash scripts/build-docs.sh` | 成功（Step 1） |

- jsdom では recharts の `ResponsiveContainer` の幅が 0 になるため、テスト実行時に「width(0) and height(0)」の警告が stderr に出る。テストは失敗しない（計画 Step 18 のとおり、グラフはグラフ枠と見出しだけを確かめる）

## 要件・ストーリーとの対応

| 要件 | ストーリー | 実装 | テスト |
|---|---|---|---|
| FR-01 | US-01 | `StatisticsController`、`StatisticsService`、`ResourceUsageResponse`、`statistics.ts` | ControllerTest、actions/statistics.test |
| FR-02 | US-02 | Controller の必須パラメータ、Service の検証、`StatisticsPeriodForm` | ServiceTest、ControllerTest（400 × 5）、StatisticsPeriodForm.test |
| FR-03 | US-04 | `@PreAuthorize`、`AdminLayout`（既存） | ControllerTest（403 × 2） |
| FR-04 | US-03 | JPQL、`overlapMinutes` | RepositoryStatisticsTest、ServiceTest |
| FR-05 | US-03 | `resourceRepository.findAll()` を起点に全件 | ServiceTest、ControllerTest、UsageTable.test |
| FR-06 | US-01 | `page.tsx`、`UsageCharts` | UsageTable.test（グラフ枠） |
| FR-07 | US-03 | `UsageCharts`、`UsageTable`、`minutesToHours` | UsageTable.test、lib/statistics.test |
| FR-08 | US-01、US-02 | `page.tsx`、`currentMonthRangeTokyo`、`StatisticsPeriodForm` | lib/statistics.test、StatisticsPeriodForm.test |
| FR-09 | US-01、US-04 | `nav-items.ts` | nav-items.test |
| FR-10 | - | Springdoc（自動） | ControllerTest（`/v3/api-docs`） |
| FR-11 | - | `requirements.md` の UC-10 | `build-docs.sh` |

## 重複ファイルの確認

- `*_modified*`・`*_new.*` のようなコピーは作っていない（`find` で確認）。既存ファイルはその場で直した

## 計画からの変更

- 一覧表を `UsageTable.tsx` に分けた（計画の設計メモどおり。設計の FC-04 では `page.tsx` 内としていた）
- `StatisticsPeriodForm` で、空欄のときにもメッセージを出すようにした（screen-spec のバリデーション「必須」に対応）。テスト 1 件を追加
- `StatisticsPeriodForm.test.tsx` では、jsdom の `datetime-local` がキー入力に対応しないため、値は `fireEvent.change` で入れた
