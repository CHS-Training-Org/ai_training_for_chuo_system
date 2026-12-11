# Integration Test Instructions

## Purpose

`GET /api/resources` の `keyword` 検索が、H2 だけでなく本番と同じ PostgreSQL でも同じ結果になることを確認する。自動テストの設定（`application-test.yml`）は H2 を使うため、PostgreSQL での確認は手動で行う。

## Scenario 1: Controller から DB までの絞り込み（自動）

- **Description**: `ResourceControllerTest`（`@SpringBootTest` と MockMvc、H2）が、リソースを DB に挿入して API を呼び、絞り込み結果を検証する
- **Test Steps**: `cd backend && ./gradlew test --tests "*ResourceControllerTest"`
- **Expected Results**: 35 件が成功。name / description の一致、大文字小文字の非区別、`%` と `_` の文字としての検索、空白のみは条件なし、description が null、MEMBER に無効なリソースが返らない、`from` / `to` との AND、カテゴリとの AND を含む
- **Cleanup**: 各テストが追加したリソースを `@AfterEach` で削除する

## Scenario 2: PostgreSQL での実機確認（手動）

自動テストの設定は `ddl-auto: create-drop` で、開発用の `bookflow` DB に向けるとテーブルが破棄される。必ず、専用の一時 DB を作って実行する。

### 1. 一時 DB を作る

```bash
docker exec ai_training_for_chuo_system_devcontainer-postgres-1 \
  psql -U bookflow -d bookflow -c "CREATE DATABASE bookflow_kwverify;"
```

### 2. 接続先を環境変数で上書きして実行する

```bash
cd backend
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/bookflow_kwverify \
SPRING_DATASOURCE_USERNAME=bookflow \
SPRING_DATASOURCE_PASSWORD=bookflow \
SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.postgresql.Driver \
SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT=org.hibernate.dialect.PostgreSQLDialect \
./gradlew test --rerun-tasks --tests "*ResourceControllerTest"
```

- **Expected Results**: 35 件が成功。`build/test-results/test/TEST-com.example.bookflow.presentation.ResourceControllerTest.xml` に `jdbc:postgresql://postgres:5432/bookflow_kwverify` と `Database version: 16.x` が出ている（H2 でなく PostgreSQL に接続した証拠）
- `HHH90000025`（`PostgreSQLDialect` を明示指定する必要はない）の警告は、上書きのために出るもので無害

### 3. 後片付け

```bash
docker exec ai_training_for_chuo_system_devcontainer-postgres-1 \
  psql -U bookflow -d bookflow -c "DROP DATABASE bookflow_kwverify;"
```

開発用 DB（`bookflow`）に影響がないことは、`information_schema.tables` の件数（6 テーブル）で確認できる。

## Scenario 3: フロントエンドから API までの結線（手動・任意）

ブラウザからのサインインはローカルでは動かないため、サインイン画面の「開発専用ロール別ログインボタン」を使う（`CLAUDE.md` の Gotcha）。

1. バックエンドを `./gradlew bootRun`、フロントエンドを `pnpm dev` で起動する
2. 開発用ログインで `/resources` を開き、キーワード欄に「会議室」などを入力して「絞り込む」を押す
3. URL に `keyword` が付き、結果が絞られること、ページ送りで `keyword` が保たれること、「リセット」で入力欄が空になり全件に戻ることを確認する
