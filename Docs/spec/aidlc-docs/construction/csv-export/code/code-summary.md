# Code Summary: csv-export

## 変更ファイル

### spec（コミット 1: docs(spec)）
- 変更: `docs-next/docs/spec/requirements.md`（UC-09、RPT-01〜08、API 権限マトリクス、画面アクセス権限、一覧の前文）
- 変更: `docs-next/docs/spec/api-spec.md`（§帳票出力、エンドポイント一覧、レスポンス形式の例外）
- 変更: `docs-next/docs/spec/screen-spec.md`（`/admin/reservations`、画面一覧、サイドナビ、全 12 画面）
- 変更: `docs-next/docs/spec/index.md`（画面数、`last_updated`）
- 変更: `docs-next/static/diagrams/spec/screen-spec-navigation.drawio`（画面遷移図にノードと遷移を追加）

### backend（コミット 2: feat(backend)）
- 新規: `domain/ReservationStatusLabel.java`、`domain/ReservationSpecifications.java`
- 新規: `application/CsvWriter.java`、`application/CsvFile.java`、`application/ReportService.java`
- 新規: `presentation/ReportController.java`
- 変更: `domain/ReservationRepository.java`（`JpaSpecificationExecutor` を継承）
- テスト（新規）: `CsvWriterTest`（17）、`ReportServiceTest`（9）、`ReservationStatusLabelTest`（1）、`ReportControllerTest`（16）

### frontend（コミット 3: feat(frontend)）
- 新規: `src/app/api/admin/reports/reservations/route.ts`（Route Handler）
- 新規: `src/app/(authenticated)/admin/reservations/page.tsx`、`ReservationCsvForm.tsx`
- 新規: `src/lib/csv-report.ts`
- 変更: `src/lib/api-client.ts`（`getRaw`）、`src/components/layout/nav-items.ts`（「予約管理」）
- テスト（新規）: `csv-report.test.ts`（9）、`api-client-raw.test.ts`（3）、`reservations-csv-route.test.ts`（6）、`ReservationCsvForm.test.tsx`（6）。変更: `nav-items.test.ts`

## 設計からの変更
- `ReservationRepository.findForReport`（JPQL）を、`ReservationSpecifications`（JPA Specification）に変えた。日時やステータスの null 判定を JPQL に持ち込むと、PostgreSQL で型推論エラーになりやすいため。既存の `ResourceSpecifications` と同じ方式で、指定された条件だけを AND で結合する。
- `from > to` は 400 `VALIDATION_ERROR`（確認済みの決定）。既存の API は日時の前後関係の違反（終了 ≦ 開始）を 422 にしているが、この API は入力パラメータの不正として 400 にした。

## 検証結果
- backend: `./gradlew test` 182 件すべて成功。`spotlessCheck` 成功。`checkstyleMain` / `checkstyleTest` は警告のみ（既存のテスト命名 ADR-018 と既存メソッド名による。新規の本体コードに警告なし）
- frontend: `pnpm test` 115 件すべて成功、`pnpm lint` 指摘なし、`pnpm format:check` 成功、`pnpm build` 成功
- 動作確認（実 PostgreSQL、cognito-local のトークン、HTTP）:
  - backend 直接: ADMIN 200（BOM、`text/csv;charset=UTF-8`、`Content-Disposition`）、期間・ステータス絞り込み、0 件はヘッダのみ、`from > to` と不正な `status` は 400、MEMBER / APPROVER は 403、未認証は 401
  - frontend 経由（開発用ログインの cookie）: Route Handler の出力が backend 直接と完全一致（`cmp`）。MEMBER は 403、未ログインは 401。ADMIN は `/admin/reservations` が表示され、MEMBER は 403 画面。サイドナビに「予約管理」

## 未確認
- ブラウザ上でのボタン操作とダウンロードの実機確認（HTTP レベルまでの確認。コンテナ内にブラウザがない）
- Excel での表示（BOM と CRLF は出力で確認したが、Excel では未確認）
- `bash scripts/build-docs.sh`（`docs` コンテナが `npm ci` に失敗して再起動を繰り返しており、実行できなかった。リンクとアンカーは手動で突き合わせた）
