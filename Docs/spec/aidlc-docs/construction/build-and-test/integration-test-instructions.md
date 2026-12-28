# Integration Test Instructions

## Purpose
Controller から Repository までを結合し、キーワード検索の JPQL が実際の SQL として動くことを確認する。

## Test Scenarios

### Scenario 1: Controller → Service → Repository（H2）
- **Description**: `GET /api/resources?keyword=` を `ResourceControllerTest`（`BaseControllerTest` 継承、MockMvc + H2）で実行する。新規 14 件
- **Setup**: テストが `JdbcTemplate` でシードを挿入し、`@AfterEach` で削除する。外部サービスは不要
- **Test Steps**: `./gradlew test --tests "*ResourceControllerTest"`
- **Expected Results**: 全 35 件が成功。名称一致、説明一致、大文字小文字の非区別、0 件、`%` と `_` の文字どおりの照合、カテゴリとの AND、MEMBER と ADMIN の inactive、空白のみ、期間との併用、`totalElements` を確認する
- **Cleanup**: テスト側で実施済み

### Scenario 2: BE → PostgreSQL → FE の画面（実施者：ユーザー）
- **Description**: H2 では検出できない、PostgreSQL での `(:category IS NULL OR ...)` の型推論を確認する（要件 R-1）。AI は DB に接続しない
- **Setup**: DevContainer の起動済みの DB を使う。`docker compose up` は実行しない。VS Code の Run and Debug で BE を起動し、FE は `pnpm dev`
- **Test Steps**: 手順は `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md` の「R-1 の確認手順」
- **Expected Results**: キーワードのみ、カテゴリ併用、日時併用が正しい件数で表示され、BE のログに `could not determine data type of parameter` などのエラーがない
- **Cleanup**: なし（読み取りのみの操作）

## 対象外
- E2E テスト（`/resources` の既存 E2E がなく、今回の受入条件にも含まれない）
- ブラウザでの画面の見た目の確認は、Scenario 2 でユーザーが行う
