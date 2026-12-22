# Integration Test Instructions

## Purpose
`POST /api/reservations` の繰り返し予約が、Controller、Service、Repository、本物の DB（PostgreSQL）を通して、仕様どおりに動くことを確認する。`V002` が、既存のデータに影響なく適用されることを確認する。

## Test Scenarios

### Scenario 1: Controller から DB まで（自動、H2）
- **Description**: `ReservationControllerTest` が `MockMvc` と H2（PostgreSQL モード）で、繰り返し予約を確認する
- **Setup**: 不要（テストが `JdbcTemplate` で必要なデータを挿入し、`@AfterEach` で後始末する）
- **Test Steps**: `cd backend && ./gradlew cleanTest test --tests "*ReservationControllerTest"`
- **Expected Results**: 34 件すべて pass
- **注意**: H2 のテストは、Flyway が無効で、エンティティから DDL を生成する（`create-drop`）。`V002` の SQL は、実行されない。このため、次の Scenario 2 で、PostgreSQL でも確認する

### Scenario 2: `V002` の PostgreSQL への適用（手動）
- **Description**: 本物の PostgreSQL に `V002` を適用し、既存のデータへの影響と、エンティティとの整合を確認する
- **Setup**: `docker compose -f .devcontainer/docker-compose.yml up -d`、既存の予約が入った DB
- **Test Steps**
  ```bash
  cd backend && ./gradlew bootRun            # 起動時に Flyway が V002 を適用し、ddl-auto: validate で検証する
  docker exec -i <postgres コンテナ名> psql -U bookflow -d bookflow -c "SELECT version, description, success FROM flyway_schema_history;"
  docker exec -i <postgres コンテナ名> psql -U bookflow -d bookflow -c "SELECT recurrence_type, recurrence_until FROM reservations;"
  ```
- **Expected Results**: `002 add reservation recurrence` が `success = t`。既存の予約は、`recurrence_type = NONE`、`recurrence_until` は NULL。`recurrence_type` は `NOT NULL DEFAULT 'NONE'` と `CHECK` を持つ。起動に成功する
- **Cleanup**: 不要

### Scenario 3: PostgreSQL に接続した API（手動）
- **Description**: 起動中の backend と PostgreSQL で、繰り返し予約の挙動を確認する
- **Setup**: backend が起動していること。検証用のデータには、目印（`purpose`）を付ける
- **Test Steps**
  ```bash
  JWT=$(bash scripts/provision-cognito.sh --jwt hanako.tanaka@example.com)
  curl -s -X POST http://localhost:8080/api/reservations -H "Authorization: Bearer $JWT" \
    -H 'Content-Type: application/json' \
    -d '{"resourceId":"<UUID>","startAt":"2027-03-08T10:00:00","endAt":"2027-03-08T12:00:00","purpose":"検証","recurrenceType":"WEEKLY","recurrenceUntil":"2027-03-29"}'
  ```
  確認する入力: 未指定（単一）、毎週、毎月（1 月 31 日から）、重複あり、21 件、20 件ちょうど、終了日なし、終了日が開始日より前、承認が必要なリソース、1 件だけのキャンセル、不明な種類
- **Expected Results**: `business-rules.md` の「入力パターンと期待される結果」のとおり
- **Cleanup**: 検証用の予約と承認ステップを、`purpose` の目印で削除する（承認ステップ → 予約の順）

### Scenario 4: 画面から API まで（手動）
- **Description**: 予約申請フォーム（`/reservations/new`）で、繰り返し予約を申請する
- **Test Steps**: `http://localhost:3000` にロール別ログインし、「繰り返し」を選び、終了日を入力して申請する。繰り返さない場合、20 件を超える場合、重複する場合も確認する
- **Expected Results**: `frontend-components.md` のユーザー操作の流れのとおり

### Scenario 5: E2E（既存の `reservation-request.spec.ts`）
- **Description**: 予約申請のハッピーパス。リソース選択欄を、`getByRole("combobox")` で探していたが、繰り返しの選択欄も `combobox` のため、名前（「リソース *」）で絞るように直した
- **実行**: `cd frontend && pnpm exec playwright install --with-deps chromium`（初回のみ）の後、`pnpm test:e2e`。CI では実行されない
