# Code Generation Plan: csv-export

このプランが Code Generation の唯一の真実の源。アプリケーションコードは workspace ルート配下に生成する（`Docs/spec/aidlc-docs/` には置かない）。

## Unit Context
- **ユニット**: csv-export（縦切り 1 本）。Issue #29、UC-09
- **要件**: FR-01〜07、NFR-01〜05（requirements.md）
- **設計**: application-design/、construction/csv-export/functional-design/
- **DB**: 変更なし。Flyway の追加なし
- **ストーリー**: User Stories はスキップのため、受入条件 5 項目（課題シート）で追跡する

## 受入条件との対応
| 受入条件 | 対応するステップ |
|---|---|
| ボタンで CSV がダウンロードされる | 9、10、11 |
| 日本語ヘッダ、UTF-8 BOM 付き | 4、5、6 |
| 期間・ステータスで絞り込める | 3、5、6 |
| MEMBER / APPROVER は 403 | 5、6 |
| CSV 生成のユニットテスト | 4 |

## Steps

### A. Spec（Spec-first。コードより先）
- [x] **Step 1**: `/update-spec` で spec を更新する
  - `docs-next/docs/spec/api-spec.md`: §帳票出力を新設し `GET /api/reports/reservations/csv`（クエリ、列、ヘッダ、エラー 400 / 401 / 403、BOM、CRLF）を追記。エンドポイント一覧表にも追加
  - `docs-next/docs/spec/screen-spec.md`: `/admin/reservations`（予約管理、ADMIN）を画面一覧・遷移図・ロール別表示・サイドナビ・画面詳細に追加。画面の総数表記を更新
  - `docs-next/docs/spec/requirements.md`: UC-09（CSV 帳票出力）を一覧と本文に追加し、一覧の前文を「UC-01〜UC-08 はベース実装、UC-09 以降は学習者拡張課題で追加したユースケース」に書き換える。API 権限マトリクスと画面アクセス権限表に行を追加
  - `docs-next/docs/spec/index.md` の画面数などの総数表記を確認
  - `bash scripts/build-docs.sh` でリンク・アンカーを検証
  - 課題シート `enhancements/intermediate/csv-export.md` の更新が必要か確認（`last_updated` など）

### B. backend（`backend/src/main/java/com/example/bookflow/`）
- [x] **Step 2**: `domain/ReservationStatusLabel`（新規）。`ReservationStatus` から日本語ラベル（ドラフト・承認待ち・承認済み・却下・キャンセル済み）
- [x] **Step 3**: `domain/ReservationSpecifications`（新規）と `ReservationRepository` の `JpaSpecificationExecutor` 継承。設計の `findForReport` から変更（null 条件を JPQL に持ち込まず PostgreSQL の型推論エラーを避けるため。`ResourceSpecifications` と同じ方式）
- [x] **Step 4**: `application/CsvWriter`（新規、RFC 4180 + CSV インジェクション対策 + CRLF）と単体テスト `CsvWriterTest`（カンマ・引用符・改行・`=+-@` 始まり・null・空行）
- [x] **Step 5**: `application/ReportService`（新規）と `application/CsvFile`（record）、`ReportServiceTest`（Mockito: 期間変換、`from > to` の `ValidationException`、ステータス未指定は全件、7 列、日本語ラベル、BOM、0 件はヘッダのみ、日時形式）
- [x] **Step 6**: `presentation/ReportController`（新規、`@PreAuthorize("hasRole('ADMIN')")`、`ResponseEntity<byte[]>`、`Content-Type` / `Content-Disposition`）と `ReportControllerTest`（ADMIN 200 + ヘッダ + BOM、MEMBER 403、APPROVER 403、未認証 401、`from > to` 400、不正な `status` 400、期間・ステータスの絞り込み）
- [x] **Step 7**: Repository のクエリ検証（H2 で null 条件・空集合を避けた呼び出しが通ること）。`ReportControllerTest` に統合して確認し、PostgreSQL との差が出る箇所は設計のメモに残す
- [x] **Step 8**: backend の検証: `./gradlew spotlessApply`、`./gradlew test`、`./gradlew checkstyleMain`

### C. frontend（`frontend/src/`）
- [x] **Step 9**: `lib/api-client.ts` にバイナリ取得（`getRaw`）を追加し、単体テストを追加
- [x] **Step 10**: Route Handler `app/api/admin/reports/reservations/route.ts`（新規）。クエリを引き継ぎ、成功は本文とヘッダをそのまま、失敗は backend のステータスと JSON を返す。テスト（MSW）
- [x] **Step 11**: `app/(authenticated)/admin/reservations/page.tsx` と `ReservationCsvForm`（新規、`from > to` の検証、ステータスのチェックボックス、`<a href download>`）。テスト（Vitest: href の組み立て、検証、ボタン無効化）
- [x] **Step 12**: `components/layout/nav-items.ts` に「予約管理」を追加し、`navItemsForRole` のテストを更新
- [x] **Step 13**: frontend の検証: `pnpm lint`、`pnpm format`、`pnpm test`、`pnpm build`

### D. まとめ
- [x] **Step 14**: 動作確認（`bootRun` と `pnpm dev`、開発専用ロール別ログインで ADMIN / MEMBER を確認し、CSV を Excel 相当で確認）。確認できない部分は明記する
- [x] **Step 15**: コード生成の記録を `Docs/spec/aidlc-docs/construction/csv-export/code/` に Markdown で残す（変更ファイルの一覧）

## コミット方針（`/commit-push` で分割）
1. `docs(spec)`: Step 1
2. `feat(backend)`: Step 2〜8
3. `feat(frontend)`: Step 9〜13
4. `chore`: AI-DLC の記録

## 前提と注意
- 既存ファイルは in-place で変更し、`_new` などの複製を作らない
- 既存の API・画面の振る舞いを変えない（追加のみ）
- 拡張ルールは適用しない（Security / Resiliency / PBT は No）
