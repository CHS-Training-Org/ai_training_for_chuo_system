# Integration Test Instructions

## Purpose
`GET /api/resources?keyword=` が、Controller、Service、Repository、DB を通して仕様どおりに動くことを確認する。frontend から backend への結合は、画面で確認する。

## Test Scenarios

### Scenario 1: Controller から DB まで（自動、H2）
- **Description**: `ResourceControllerTest` が `MockMvc` と H2（PostgreSQL モード）で、`keyword` の検索条件を確認する
- **Setup**: 不要（テストが `JdbcTemplate` で必要なデータを挿入し、後始末する）
- **Test Steps**: `cd backend && ./gradlew cleanTest test --tests "*ResourceControllerTest"`
- **Expected Results**: 32 件すべて pass
- **Cleanup**: 不要
- **注意**: H2 と PostgreSQL は、LIKE の挙動（`ESCAPE` の扱いなど）が異なりうる。このため、次の Scenario 2 で、PostgreSQL でも確認する

### Scenario 2: 実際の PostgreSQL と API（手動）
- **Description**: 起動中の backend と PostgreSQL で、`keyword` の結果を確認する
- **Setup**
  ```bash
  docker compose -f .devcontainer/docker-compose.yml up -d
  cd backend && ./gradlew bootRun &
  # 初期データは scripts/seed.sql（投入済みなら不要）
  ```
- **Test Steps**
  ```bash
  JWT=$(bash scripts/provision-cognito.sh --jwt hanako.tanaka@example.com)
  curl -s -G "http://localhost:8080/api/resources" -H "Authorization: Bearer $JWT" --data-urlencode "keyword=会議"
  ```
  確認する入力: 未指定、`会議`、`4k`（小文字）、空文字、半角空白、`%`、`_`、`\`、`会議\`、`会議` と `category` の併用、`4k` と期間指定の併用
- **Expected Results**: 要件定義書（FR-01〜10）と `business-rules.md` の入力パターンの表のとおり
- **Cleanup**: 不要（データを変更しない）

### Scenario 3: 画面から API まで（手動）
- **Description**: ロール別ログインで `/resources` を開き、画面の動作を確認する
- **Test Steps**: `http://localhost:3000` を開く。キーワードを入力して「絞り込む」を押し、カテゴリや期間との併用、欄を空にした解除、ページ送りでの保持、0 件の文言を確認する
- **Expected Results**: `frontend-components.md` のユーザー操作の流れのとおり
