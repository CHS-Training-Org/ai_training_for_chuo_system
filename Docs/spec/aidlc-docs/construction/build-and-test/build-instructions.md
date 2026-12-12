# Build Instructions

## Prerequisites
- **Build Tool**: Gradle wrapper（backend、Java 25）、pnpm（frontend、Node）
- **Dependencies**: backend は Gradle が解決。frontend は `pnpm install`
- **Environment Variables**: frontend は `frontend/.env.local`（`.env.local.example` をコピー）。backend は既定で `jdbc:postgresql://localhost:5432/bookflow`（`DB_URL` / `DB_USERNAME` / `DB_PASSWORD` で上書き）
- **System Requirements**: DevContainer（postgres と cognito-local が起動していること）

## Build Steps

### 1. Install Dependencies
```bash
cd frontend && pnpm install
```

### 2. Configure Environment
```bash
cp frontend/.env.local.example frontend/.env.local   # 初回のみ
bash scripts/provision-cognito.sh                    # 初回のみ。出力値を .env.local に記入
docker compose -f .devcontainer/docker-compose.yml up -d
```

### 3. Build All Units
```bash
cd backend && ./gradlew clean build     # テストと Checkstyle を含む
cd frontend && pnpm build
```

### 4. Verify Build Success
- **Expected Output**: backend は `BUILD SUCCESSFUL`（`build/libs/bookflow-0.0.1-SNAPSHOT.jar`）。frontend は `Compiled successfully` で、ルート一覧に `/admin/reservations` と `/api/admin/reports/reservations` が出る
- **Common Warnings**: Checkstyle の `MethodName` 警告（既存のテスト命名 ADR-018 による。新規コードの対象ではない）

## Troubleshooting

### `bash scripts/build-docs.sh` が失敗する（docs コンテナが再起動を繰り返す）
- **Cause**: docs コンテナから `package-lock.json` が見えず `npm ci` が失敗している（古いコンテナの bind mount）
- **Solution**: ホスト側で docs コンテナを再作成する（`docker compose -f .devcontainer/docker-compose.yml up -d --force-recreate docs`）。コンテナ内からは直せない

### backend が起動しない
- **Cause**: postgres 未起動、または DB 認証情報の不一致
- **Solution**: `docker compose ... up -d` で postgres を起動し、`DB_URL` などを確認する
