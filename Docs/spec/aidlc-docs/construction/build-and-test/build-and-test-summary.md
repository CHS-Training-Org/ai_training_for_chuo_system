# Build and Test Summary

## Build Status
- **Build Tool**: Gradle 、pnpm
- **Build Status**: Success（backend `./gradlew clean build`、frontend `pnpm build`）
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`、`frontend/.next/`

## Test Execution Summary

### Unit Tests
- **backend**: 182 件、成功 182、失敗 0、スキップ 0
- **frontend**: 115 件（16 ファイル）、成功 115、失敗 0
- **このユニットで追加**: backend 43 件（CsvWriter 17、ReportService 9、ReservationStatusLabel 1、ReportController 16）、frontend 24 件（csv-report 9、api-client-raw 3、route 6、ReservationCsvForm 6）と nav-items の更新
- **Status**: Pass

### Integration Tests
- **H2 の結合テスト**: `ReportControllerTest` 16 件、Pass
- **実環境（PostgreSQL、cognito-local、HTTP）**: backend 直接と frontend 経由で確認済み。Pass
- **Status**: Pass（ブラウザ操作を除く）

### Static Checks
- `spotlessCheck`: Pass
- `checkstyleMain` / `checkstyleTest`: 警告のみ（既存のテスト命名と既存メソッド名。新規の本体コードは警告なし）
- `pnpm lint`: 指摘なし。`pnpm format:check`: Pass

### Performance / Contract / Security / E2E Tests
- **Performance**: 対象外。ページネーションなしの全件出力だが、管理者向けの帳票で、メモリ上の一括組み立て（`ResponseEntity<byte[]>`）を設計で選択済み。数万件規模を超える運用になれば、ストリーミングへの変更を検討する
- **Contract**: 対象外（`api-spec.md` §帳票出力 と `ReportControllerTest` で担保）
- **Security**: ADMIN 限定（403 / 401 を自動テストと実環境で確認）、CSV インジェクション対策（`CsvWriterTest`）。脆弱性スキャンは未実施
- **E2E（Playwright）**: 追加なし。既存の E2E は管理者のナビ項目を参照しておらず影響なし

## 未確認
- ブラウザでのボタン操作とダウンロード、Excel での表示
- `bash scripts/build-docs.sh`（docs コンテナが `npm ci` に失敗して再起動を繰り返しているため）。PR の前にホストで docs コンテナを再作成して確認する
- PostgreSQL の本番相当環境での大量データの挙動

## Overall Status
- **Build**: Success
- **All Tests**: Pass
- **Ready for Operations**: Yes（CI の `CI Frontend` / `CI Backend` が品質ゲート）
