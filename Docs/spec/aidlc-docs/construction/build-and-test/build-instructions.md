# Build Instructions

## Prerequisites
- **Build Tool**: backend は Gradle wrapper（`./gradlew`、Java 25）、frontend は pnpm 11.5（Node は devcontainer 同梱）
- **Dependencies**: devcontainer に導入済み。backend は Gradle が取得、frontend は `pnpm install`
- **Environment Variables**: `frontend/.env.local`（`cp frontend/.env.local.example frontend/.env.local` のうえ、`COGNITO_USER_POOL_ID`、`COGNITO_CLIENT_ID`、`COGNITO_ISSUER` を設定）
- **System Requirements**: devcontainer（postgres、cognito-local などのサービスが起動していること）

## Build Steps

### 1. 依存関係
```bash
cd frontend && pnpm install
```
backend の依存は、`./gradlew` の実行時に自動で解決される。

### 2. backend のコンパイルと整形・静的検査
```bash
cd backend
./gradlew spotlessApply compileJava compileTestJava   # 整形してコンパイル
./gradlew spotlessCheck checkstyleMain                # 整形と静的検査の検証
```

### 3. frontend の整形・静的検査・型
```bash
cd frontend
pnpm format          # 整形
pnpm format:check    # 整形の検証（CI でも実行）
pnpm lint            # oxlint
npx tsc --noEmit     # 型チェック
```

### 4. DB マイグレーション（`V002`）の適用と検証
backend を起動すると、Flyway が `V002` を適用し、`ddl-auto: validate` で、エンティティとスキーマの整合が検証される。

```bash
cd backend && ./gradlew bootRun
```
- 起動ログに、`Migrating schema "public" to version "002 - add reservation recurrence"` と `Successfully applied 1 migration` が出ること。
- `Started BookflowApplication` が出れば、エンティティとスキーマの整合が取れている（不整合があれば、`Schema-validation` のエラーで起動に失敗する）。

### 5. ドキュメントサイト
```bash
bash scripts/build-docs.sh
```
docs コンテナの中でビルドされ、リンク・アンカーの破損があると失敗する。

### 6. 検証
- **Expected Output**: 各コマンドが終了コード 0 で終わる
- **Build Artifacts**: backend は `backend/build/`、docs は `docs-next/build/`（どちらも git 管理外）
- **Common Warnings**
  - `checkstyleMain` が `ReservationRepository` の `MethodName` 警告 2 件を出す（既存）。
  - `scripts/build-docs.sh` が `onBrokenMarkdownLinks` の非推奨警告を出す（既存）。

## Troubleshooting

### docs コンテナが再起動を繰り返す（`npm ci` が `EUSAGE` で失敗）
- **Cause**: docs コンテナが `/workspace/docs-next/package-lock.json` を読めない状態になることがある（マウントの不整合が疑われる）。`scripts/build-docs.sh` は「container is restarting」で失敗する
- **Solution**: devcontainer の再ビルド（Rebuild Container）では、docs コンテナは再作成されないことがある（設定が変わっていないサービスは使い回される）。`docker inspect` で docs コンテナの `/workspace` のマウント元が、作業コンテナのものと違い、空なら、docs コンテナだけを作り直す: `docker compose -p ai_training_for_chuo_system_devcontainer -f .devcontainer/docker-compose.yml --project-directory <ホスト側の .devcontainer のパス> up -d --force-recreate --no-deps docs`（ホスト側のパスは、compose のラベル `com.docker.compose.project.working_dir` で分かる。作業コンテナの中から実行するときは、`--project-directory` にホスト側のパスを必ず指定する）

### 起動時に `Schema-validation: missing column` や `wrong column type`
- **Cause**: `Reservation` エンティティのカラム定義と、`V002` の SQL が一致していない
- **Solution**: カラム名、型、NULL 可否を、`V002` と合わせる

### Gradle のコンパイルエラー（`CreateReservationRequest` の引数の数）
- **Cause**: `CreateReservationRequest` に `recurrenceType`、`recurrenceUntil` を追加したため、旧い 5 引数の呼び出しが残っている
- **Solution**: 呼び出し元に、`null, null` を追加する
