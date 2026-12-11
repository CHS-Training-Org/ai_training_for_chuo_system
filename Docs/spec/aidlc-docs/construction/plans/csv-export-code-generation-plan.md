# Code Generation Plan（ユニット: csv-export）

**このファイルが Code Generation の唯一の真実の源である。** Part 2 はこの順序どおりに進め、各ステップの完了直後にチェックを付ける。

## ユニットの文脈

- **ユニット**: `csv-export`（縦切り 1 本。ユーザーストーリーは作成していない）
- **要件トレーサビリティ**: RPT-01〜07（`requirements.md` UC-09）、FR-01〜15、NFR-P/R/S/M/T、TR-01〜05
- **設計の出典**: `construction/csv-export/functional-design/`（4 ファイル）、`nfr-requirements/`（2 ファイル）
- **依存**: 既存の `ReservationRepository`・`Reservation`・`ValidationException`・`GlobalExceptionHandler`・`SecurityConfig`（`@EnableMethodSecurity`）、FE の `getAccessToken`・`labels.ts`・`nav-items.ts`
- **DB**: 変更なし（Flyway なし）
- **コードの置き場所**: ワークスペース直下（`backend/`・`frontend/`）。`Docs/spec/aidlc-docs/` にはコードを置かない
- **仕様**: update-spec 済み（`api-spec.md`・`screen-spec.md`・`requirements.md`）

## 作業の順序の方針

1. 最初に jqwik と JUnit 6 の互換性を確かめる（動かなければ停止して相談）
2. バックエンドを、純粋なロジック（テスト容易）→ Repository → Service → Controller の順に作る
3. フロントエンドを、Route Handler → ページ → ナビの順に作る
4. 各層で、実装と同じステップに単体テストを含める

## Part 2 のステップ

### A. 準備と PBT の足場

- [x] **Step 1: jqwik の追加と互換性の確認（最初に必ず行う）**
  - `backend/build.gradle.kts` に `testImplementation("net.jqwik:jqwik:1.10.2")` を追加
  - `backend/src/test/resources/jqwik.properties`（`jqwik.tries.default = 1000`）を作成
  - `backend/.gitignore` に `.jqwik-database` を追加（`backend/.gitignore` が既に存在する）
  - 最小のプロパティテスト `JqwikSmokeTest`（任意の文字列の長さが 0 以上）を作り、`./gradlew test --tests "*JqwikSmokeTest"` を実行
  - **【結果: jqwik 1.10.2 は JUnit 6.0.3 上で動作した（1000 試行を確認）】動かない場合は、ここで停止して報告する。** 勝手に別方式へ切り替えない。動いたらスモークテストを削除する（Step 4 の本テストに置き換わる）
  - 既存テストが壊れていないことを `./gradlew test` で確認

### B. バックエンド：純粋なロジック（application）

- [x] **Step 2: `ReservationCsvRow`**（record）作成 — `backend/src/main/java/com/example/bookflow/application/ReservationCsvRow.java`。`from(Reservation)` ファクトリを持つ（トランザクション内で呼ぶ旨を Javadoc に書く）
- [x] **Step 3: `ReservationCsvFormatter`** 作成 — `.../application/ReservationCsvFormatter.java`。`header()`・`row(...)`・`static sanitize`・`static escape`・`static statusLabel`（BR-4・BR-5）。BOM の書き出しは Service 側
- [x] **Step 4: Formatter の単体テスト（例示ベース）** — `backend/src/test/java/com/example/bookflow/application/ReservationCsvFormatterTest.java`。ヘッダ文字列、`,` `"` 改行のエスケープ、`=` `+` `-` `@` の前置、`'` 始まりを二重にしない、`null`、日時の整形、5 ステータスのラベル（`labels.ts` と同一）、行末 `\r\n`
- [x] **Step 5: PBT 用のテスト支援クラス** — `backend/src/test/java/com/example/bookflow/support/RfcCsvParser.java`（RFC 4180 の読み戻し）と `ReservationCsvRowArbitraries.java`（生成器。PBT-07）
- [x] **Step 6: Formatter の PBT** — `ReservationCsvFormatterPropertyTest.java`。P-01（エスケープの round-trip）、P-02（sanitize の invariant）、P-03（sanitize の idempotence）、P-04（行数・列数・BOM の invariant）、P-05（全体の round-trip）。シードと縮小を無効にしない（PBT-08）
- [x] **Step 7: `ReservationReportCriteria`**（record + `of`）と単体テスト — `.../application/ReservationReportCriteria.java`、`.../application/ReservationReportCriteriaTest.java`。半開区間、番兵値、`from > to` で `ValidationException`、`from == to` は有効、`status` の既定と明示 DRAFT。PBT の P-06 は同じテストクラスに `@Property` で含める

### C. バックエンド：Repository・Service・Controller

- [x] **Step 8: `ReservationRepository.findForReport`** 追加 — `.../domain/ReservationRepository.java`（`Slice` を返す JPQL。`JOIN FETCH`。`ORDER BY startAt, id`）
- [x] **Step 9: `ReservationReportService`** 作成 — `.../application/ReservationReportService.java`。`writeCsv(criteria, OutputStream)`：BOM → ヘッダ → 500 件ずつ（`TransactionTemplate` 読み取り専用で取得・DTO 化）→ 書き出し → ページごとに `flush`。エラー処理（BR-7）と INFO 構造化ログ（NFR-S6）。ログに載せるユーザー ID は呼び出し側から渡す
- [x] **Step 10: Service のテスト** — `.../application/ReservationReportServiceTest.java`（H2 を使う `@SpringBootTest` か既存の流儀に合わせる）。期間の境界（`from` 当日 0:00 は含む、`to` の翌日 0:00 は含まない）、`status` の絞り込み、DRAFT の除外、並び順（`startAt, id`）、0 件でヘッダのみ、500 件超（501 件など）の複数ページで重複・欠落がない、BOM が 1 回
- [x] **Step 11: `ReportController`** 作成 — `backend/src/main/java/com/example/bookflow/presentation/ReportController.java`。`@PreAuthorize("hasRole('ADMIN')")`、`@DateTimeFormat(iso = DATE)`、`Criteria.of` で検証してから `StreamingResponseBody` を返す。ヘッダ（`Content-Type`・`Content-Disposition`・`Cache-Control`）
- [x] **Step 12: Controller 結合テスト** — `backend/src/test/java/com/example/bookflow/presentation/ReportControllerTest.java`（`BaseControllerTest`）。ADMIN で 200・ヘッダ・BOM・本文（`asyncStarted` → `asyncDispatch`）、MEMBER / APPROVER で 403、不正な日付・`from > to`・不正な `status` で 400、絞り込みの確認、0 件
- [x] **Step 13: ASYNC ディスパッチと Spring Security の確認（設計リスク）** — Step 12 のテストで、書き出し後に AccessDenied が出ないか、ログを確認する。問題があれば停止して報告する（`SecurityConfig` の調整 / `byte[]` 方式への切り替えは再相談）
  - **【結果: 問題なし。`MockMvc` は認証情報をテスト用ホルダーに置くため本件の検証にならないと判断し、実 Tomcat（RANDOM_PORT）で Bearer JWT を送る `ReportStreamingSecurityTest` を追加（計画外のテスト追加）。ASYNC ディスパッチで AccessDenied は発生せず、`SecurityConfig` の変更は不要】**
- [x] **Step 14: バックエンドの検証** — `./gradlew spotlessApply`、`./gradlew checkstyleMain`、`./gradlew test`（全件）

### D. フロントエンド

- [x] **Step 15: Route Handler** 作成 — `frontend/src/app/api/reports/reservations/csv/route.ts`（BR-8。`getAccessToken`、ホワイトリスト、ストリーム中継、502）
- [x] **Step 16: Route Handler のテスト** — `frontend/tests/unit/server/reports-csv-route.test.ts`（既存の `tests/unit/server/actions` の流儀に合わせる。トークンなし 401、転送されるクエリ、空文字・許可外の除外、`Content-Disposition` の引き継ぎ、BE の 403 のそのまま返却、`fetch` 例外で 502）
- [x] **Step 17: `/admin/reports` ページ** 作成 — `frontend/src/app/(authenticated)/admin/reports/page.tsx`（Server Component、ネイティブ GET フォーム。`labels.ts` を再利用）
- [x] **Step 18: ナビ項目** — `frontend/src/components/layout/nav-items.ts` に「帳票出力」を追加し、`frontend/tests/unit/layout/nav-items.test.ts` を更新
- [x] **Step 19: フロントエンドの検証** — `pnpm lint`、`pnpm format`、`pnpm format:check`、`pnpm test`

### E. ドキュメントと総括

- [x] **Step 20: コード要約** — `Docs/spec/aidlc-docs/construction/csv-export/code/summary.md`（作成・変更ファイル一覧、PBT の準拠状況（PBT-02/03/07/08/09）、確認できなかった点）

## 想定規模

- 20 ステップ。新規ファイル約 14（BE 本体 6 + BE テスト 6〜7 + FE 3〜4）、変更 5（`ReservationRepository`・`build.gradle.kts`・`backend/.gitignore`・`nav-items.ts` とそのテスト）。

## 計画の外のこと（やらない）

- Flyway・DB 変更、`SecurityConfig` の変更（Step 13 で必要と分かった場合は、停止して相談する）、`api-client.ts` の変更、E2E（Playwright）テストの追加、ADR の追加。
- コミット・push（`/commit-push` で学習者が行う）。
