# Integration Test Instructions

## Purpose
Controller から Service、Repository、DB（H2）までを通した動作を確認する。

## Test Scenarios

### Scenario 1: `GET /api/resources?keyword=...`（Controller、Service、Repository、DB）
- **Description**: `keyword` による絞り込みが、ロール、category、期間指定と組み合わせて動く
- **Setup**: `ResourceControllerTest` が `JdbcTemplate` でテストデータを挿入する（`BaseControllerTest`、`@SpringBootTest`、H2）
- **Test Steps**: `./gradlew test --tests "*ResourceControllerTest"`
- **Expected Results**: 33 件 pass（`keyword` の 12 件を含む）
- **Cleanup**: `@AfterEach` でテストデータを削除する（自動）

### Scenario 2: `Specification` と H2（Repository、DB）
- **Description**: LIKE の一致、大文字小文字の無視、エスケープ、NULL の `description` を、実際の SQL で確認する
- **Test Steps**: `./gradlew test --tests "*ResourceSpecificationsTest"`
- **Expected Results**: 14 件 pass

## 範囲外（実施しない）
- **Playwright の結合テスト**: 要件の確認（Q10）で、今回の範囲に含めないと決定した
- **PostgreSQL 実機での確認**: ローカルでは H2 のみ。必要なら、`docker compose -f .devcontainer/docker-compose.yml up -d` で PostgreSQL を起動し、`./gradlew bootRun` で起動して、`/resources` で手動確認する。`lower()` と `like ... escape` は標準 SQL なので、同じように動く想定

## 手動での確認（任意）
1. `docker compose -f .devcontainer/docker-compose.yml up -d`、`cd backend && ./gradlew bootRun`、`cd frontend && pnpm dev`
2. サインイン画面の「開発専用ロール別ログインボタン」でログインする
3. `/resources` で、キーワードを入力して「絞り込む」を押す（名前または説明に一致する結果だけが残る）、空にして押す（解除される）、`%` を入力する（`%` を含むものだけが残る）、カテゴリや空き確認期間と同時に指定する
