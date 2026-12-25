# Build Instructions

## Prerequisites

- **Build Tool**: Gradle wrapper（BE、Java 25）、pnpm（FE）
- **Dependencies**: DevContainer 内に導入済み。DB は `postgres` コンテナ
- **Environment Variables**: DevContainer 内では設定済み（`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`COGNITO_JWKS_URI`）。FE は `frontend/.env.local`
- **System Requirements**: 特別な要件なし

## Build Steps

### 1. Backend

```bash
cd backend
./gradlew spotlessCheck checkstyleMain checkstyleTest test --offline
```

### 2. Frontend

```bash
cd frontend
pnpm lint
pnpm format:check
pnpm exec tsc --noEmit
```

### 3. 仕様書（docs-next）

ローカルでは docs コンテナが起動時の `npm ci` で失敗するため、`bash scripts/build-docs.sh` は実行できない。PR の CI（Docs Check (docs-next)、`.github/workflows/docs-check.yml`）で代替する。

## Verify Build Success

- **Expected Output**: BE は `BUILD SUCCESSFUL`、FE は lint・format・tsc が指摘なし
- **Common Warnings**: Checkstyle の `MethodName` の警告（テストメソッド名が ADR-018 の `methodName_condition_expectedBehavior` 形式のため。今回の変更前から同種の警告があり、161 件のうち 35 件が今回の追加分）

## Troubleshooting

- **Gradle が依存を取得できない**: `--offline` を外す、または一度ネットワークのある状態で実行する
- **Spotless の違反**: `./gradlew spotlessApply` で整形する
