# Code Generation Plan - usage-statistics（単一ユニット）

> この計画が Code Generation の唯一の真実の源。生成中は各ステップ完了時に `[x]` に更新する。

- **作成日時**: 2026-12-21T07:40:24Z
- **承認**: 2026-12-21（Step 8 に秒なしの日時のテストを追加したうえで承認）
- **Issue**: #28
- **ブランチ**: `feature/CHS-aoki-kazuhiko/28-usage-statistics`

## Unit Context
- **要件**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-01〜FR-11、受入条件、スコープ外）
- **ストーリー**: `Docs/spec/aidlc-docs/inception/user-stories/stories.md`（US-01〜US-04）
- **設計**: `Docs/spec/aidlc-docs/inception/application-design/`（BC-01〜BC-06、FC-01〜FC-09）
- **依存**: 既存の `GlobalExceptionHandler`（400・403）、`AdminLayout`（403 画面）、`createApiClient`、`ResourceRepository.findAll`。他のユニットへの依存なし
- **DB**: スキーマ変更なし（Flyway のマイグレーション不要）。読み取りのみ
- **既存ファイル**: `Docs/spec/aidlc-docs/inception/reverse-engineering/code-structure.md` に従い、既存ファイルはその場で直す（コピーは作らない）

## 設計メモ（実装に落とすときの決め事）
- 重なりの条件は `r.startAt < :to AND r.endAt > :from`（半開区間。隣接は重ならない）。`status = :status` に `APPROVED` を渡す
- 切り詰めた分数は `Duration.between(max(startAt, from), min(endAt, to)).toMinutes()`
- 並び順は `totalMinutes` の降順、同じなら `resourceName` の昇順（`Comparator`）
- 当月の計算は `Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Tokyo", year: "numeric", month: "2-digit" })` で年と月を取り、`YYYY-MM-01T00:00` を組み立てる。12 月は翌年 1 月に繰り上げる
- 画面の `from`・`to` は `datetime-local` の値（`YYYY-MM-DDTHH:mm`、秒なし）のまま API に渡す。Spring の `LocalDateTime` がこの形を受け付けることを Step 8 のテストで確かめる
- 一覧表は、テストしやすいよう `UsageTable.tsx`（Server Component として使える、`"use client"` なしの部品）に分ける。設計の FC-04 で「`page.tsx` 内」としていたものの置き場所だけを変える
- UI の要素には `data-testid` を付ける（例：`statistics-period-from-input`、`statistics-period-submit-button`、`statistics-usage-table`）

## Steps

### A. Spec-first
- [x] Step 1: `/update-spec` で仕様書を更新する（FR-10、FR-11、影響する spec の一覧どおり）
  - `docs-next/docs/spec/api-spec.md`: §統計 に `GET /api/statistics/resources`（ADMIN、`from`・`to` 必須、400・403、レスポンスの項目、集計ルール、並び順）
  - `docs-next/docs/spec/screen-spec.md`: `/admin/statistics`（期間の入力・当月の初期値 Asia/Tokyo・グラフ 2 つ・一覧表・0 件の表示）、サイドナビの ADMIN メニュー、画面の総数表記を 12 に
  - `docs-next/docs/spec/requirements.md`: UC-10（利用統計）を追加、一覧の前文を件数を書かない形に、API 権限マトリクス・画面アクセス権限に追加。UC-08 は書き換えない
  - `docs-next/docs/spec/index.md`: 画面の総数表記を 12 に
  - frontmatter の `timestamp` を当日に。運営ノート（`ops-note/index.html`）の写し元に当たらないことを確認する
  - 実施結果: UC-10 の機能要件の ID は、既存の DASH-01・DASH-02（ダッシュボード要件）との衝突を避け STAT-01〜STAT-05 とした（学習者の選択、各行に課題シートの DASH-xx を併記）。`requirements.md` の「重複予約チェック仕様」に明示アンカー `#reservation-overlap` を追加。画面遷移図（`docs-next/static/diagrams/spec/screen-spec-navigation.drawio`）に `/admin/statistics` のノードを追加。api-spec に「秒を省略した形も受け付ける」と明記（Step 8 で確認）。`bash scripts/build-docs.sh` 成功

### B. Repository（BE）
- [x] Step 2: `backend/src/main/java/com/example/bookflow/domain/ReservationRepository.java` に `findOverlappingByStatusFetch(status, from, to)`（JPQL、`resource` を JOIN FETCH）を追加する（FR-04、US-03）

### C. Business Logic（BE）
- [x] Step 3: `backend/src/main/java/com/example/bookflow/presentation/dto/ResourceUsageResponse.java`（record）を新規作成する（FR-01、FR-05）
- [x] Step 4: `backend/src/main/java/com/example/bookflow/application/StatisticsService.java` を新規作成する。`resourceUsage(from, to)`（`from >= to` で `ValidationException`、全リソース＋重なる APPROVED 予約から集計、並び替え）と `overlapMinutes`（FR-02、FR-04、FR-05、US-02、US-03）

### D. API Layer（BE）
- [x] Step 5: `backend/src/main/java/com/example/bookflow/presentation/StatisticsController.java` を新規作成する。`GET /api/statistics/resources`、`@PreAuthorize("hasRole('ADMIN')")`、`from`・`to` は必須の `@RequestParam`。Javadoc を付ける（FR-01〜FR-03、FR-10、US-02、US-04）

### E. BE テスト
- [x] Step 6: `backend/src/test/java/com/example/bookflow/application/StatisticsServiceTest.java`（Mockito）を新規作成する（US-02、US-03）
  - `overlapMinutes`: 期間内に収まる／開始前からはみ出す／終了後にはみ出す／両側にはみ出す（12/1〜1/1 で 44,640 分）
  - 件数と合計（a/b/c で 3 件・300 分）
  - 予約 0 件のリソースと無効なリソースが 0 で含まれ、`isActive` が返る
  - 並び順（合計分数の降順、同じなら名前の昇順）
  - `from == to`、`from > to` で `ValidationException`
- [x] Step 7: `backend/src/test/java/com/example/bookflow/domain/ReservationRepositoryStatisticsTest.java` を新規作成する。JPQL の絞り込みは Mockito では確かめられないため、`ResourceSpecificationsTest` と同じく `@SpringBootTest` + `@ActiveProfiles("test")` で H2 に対して確かめる。`JdbcTemplate` で専用の固定 UUID のデータを入れ、`@AfterEach` で消す（US-03）
  - 期間と重なる予約は取れる（はみ出すものを含む）
  - 隣接して重ならない予約（`end_at == from`、`start_at == to`）は取れない
  - PENDING・REJECTED・CANCELLED・DRAFT は取れない
- [x] Step 8: `backend/src/test/java/com/example/bookflow/presentation/StatisticsControllerTest.java`（`BaseControllerTest`、H2 結合）を新規作成する（US-02、US-03、US-04、FR-10）
  - ADMIN で 200。シードした予約で、期間に切り詰めた分数と件数、項目名（`isActive` など）が返る
  - `from`・`to` が秒なし（`YYYY-MM-DDTHH:mm`。画面の `datetime-local` が送る形）でも 200 になる
  - MEMBER・APPROVER で 403 `FORBIDDEN`
  - `from` だけ／`to` だけ／両方なし／`from >= to` で 400 `VALIDATION_ERROR`
  - `/v3/api-docs` に `/api/statistics/resources` が載っている

### F. Frontend
- [x] Step 9: `recharts` を `frontend/package.json` に追加する（`pnpm add recharts`。React 19 に対応した版を確認する）（FR-06）
- [x] Step 10: `frontend/src/lib/types/api.ts` に `ResourceUsageResponseSchema` と型を追加する（FR-01）
- [x] Step 11: `frontend/src/server/actions/statistics.ts` を新規作成する（`getResourceUsageAction(from, to)`）（FR-01、FR-08）
- [x] Step 12: `frontend/src/lib/statistics.ts` を新規作成する（`currentMonthRangeTokyo(now)`、`minutesToHours(minutes)`）（FR-07、FR-08、US-01）
- [x] Step 13: `frontend/src/app/(authenticated)/admin/statistics/` に次を作る（FR-06〜FR-08、US-01〜US-03）
  - `StatisticsPeriodForm.tsx`（Client。`from < to` でなければメッセージを出し遷移しない。正しければ `?from=&to=` へ `router.push`）
  - `UsageCharts.tsx`（Client。recharts の棒グラフを 2 つ：件数、合計時間）
  - `UsageTable.tsx`（一覧表。全件 0 なら「承認済みの予約はありません」）
  - `page.tsx`（Server。`from`・`to` がそろっていなければ当月。Action を呼び、400 などのエラーはメッセージで表示する）
- [x] Step 14: `frontend/src/components/layout/nav-items.ts` の `ADMIN_ITEMS` に「利用実績」（`/admin/statistics`）を追加する（FR-09、US-01、US-04）

### G. FE テスト
- [x] Step 15: `frontend/tests/unit/lib/statistics.test.ts` を新規作成する（US-01）
  - UTC 2026-11-30T16:00Z → `2026-12-01T00:00`〜`2027-01-01T00:00`
  - UTC 2026-12-31T14:59Z（日本時間 12/31 23:59）は 12 月、UTC 2026-12-31T15:00Z（日本時間 1/1 0:00）は 2027 年 1 月
  - `minutesToHours`: 90 → "1.5"、0 → "0.0"、300 → "5.0"
- [x] Step 16: `frontend/tests/unit/server/actions/statistics.test.ts` を新規作成する。MSW で `from`・`to` のクエリと Zod の検証を確かめる（FR-01、FR-08）
- [x] Step 17: `frontend/tests/unit/app/admin/statistics/StatisticsPeriodForm.test.tsx` を新規作成する（US-02）
  - 正しい期間で `router.push` に `?from=&to=` が渡る
  - `from > to`、`from == to` でメッセージが出て `router.push` が呼ばれない
- [x] Step 18: `frontend/tests/unit/app/admin/statistics/UsageTable.test.tsx` を新規作成する。件数・時間（小数 1 桁）・状態の表示、全件 0 のメッセージ（US-01、US-03）。`UsageCharts` は jsdom では描画を確かめられないため（幅 0）、`ResizeObserver` を置き換えたうえで、2 つのグラフの見出しが出て例外にならないことだけを確かめる
- [x] Step 19: `frontend/tests/unit/layout/nav-items.test.ts` に、ADMIN には「利用実績」が出て、MEMBER・APPROVER には出ないことを追加する（FR-09、US-04）

### H. 検証と記録
- [x] Step 20: BE: `./gradlew spotlessApply checkstyleMain test`。FE: `pnpm lint`、`pnpm format`、`pnpm format:check`、`pnpm test`、`pnpm build`。失敗したら原因を直す
- [x] Step 21: コード生成のまとめを `Docs/spec/aidlc-docs/construction/usage-statistics/code/summary.md` に作る（新規と変更のファイル一覧、要件とストーリーの対応、重複ファイルがないことの確認）

### I. コミット（実装の承認後。`/commit-push` で分割案・ブランチ・push の有無を確認してから実行。push は学習者が行う）
- [ ] Step 22: 次のように分け、仕様書を先にする（Conventional Commits。本文の末尾、Co-Authored-By の行の前に `Refs #28` を入れる想定。`/commit-push` のときに確認する）
  1. `docs(spec): ...`（Step 1）
  2. `feat(backend): ...`（Step 2〜8）
  3. `feat(frontend): ...`（Step 9〜19）
  - AI-DLC の記録は別に扱う。前の作業の記録の初期化は `chore: 前の作業の AI-DLC 記録を初期化する` として分ける。今回の記録（`Docs/spec/aidlc-state.md`、`aidlc-audit.md`、`aidlc-docs/`）は STEP-04 と同じく、レビューが終わってマージする直前にまとめてコミットする

## ストーリーとの対応

| ストーリー | Step |
|---|---|
| US-01 初めて開いたときに当月の実績が見える | 1、12〜15、18、19 |
| US-02 期間を変えて見直せる | 1、4〜6、8、13、17 |
| US-03 件数と合計時間を正しく読み取れる | 2〜4、6〜8、13、18 |
| US-04 ADMIN 以外は見られない | 5、8、14、19 |

## 見積もり
- 22 ステップ。新規ファイルは BE 6（本体 3、テスト 3）、FE 9（本体 6、テスト 3）前後。変更ファイルは BE 1、FE 4（`api.ts`、`nav-items.ts`、`nav-items.test.ts`、`package.json` と lock）。仕様書 4
