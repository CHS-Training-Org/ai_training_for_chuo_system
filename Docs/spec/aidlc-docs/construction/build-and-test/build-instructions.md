# Build Instructions

## Prerequisites
- **Build Tool**: Gradle wrapper（Java 25）/ pnpm（Node.js）
- **Dependencies**: `backend/build.gradle.kts`、`frontend/package.json`（本課題で追加した依存はない）
- **Environment Variables**: ビルドとユニット・結合テストには不要（テストは H2 とモックを使う）。画面を動かすときは `frontend/.env.local`（`cp frontend/.env.local.example frontend/.env.local`）
- **System Requirements**: Gradle daemon はメモリを使うため、他の重い処理と並行しない

## Build Steps

### 1. バックエンド
```bash
cd backend
./gradlew clean build        # Spotless チェック・Checkstyle・テストを含む
```
- **Expected Output**: `BUILD SUCCESSFUL`
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`
- **Common Warnings**: Checkstyle の `MethodName` 警告（テストの `メソッド名_条件_結果` 形式による）。severity は warning でビルドは失敗しない

### 2. フロントエンド
```bash
cd frontend
pnpm install
pnpm lint && pnpm format:check
pnpm build
```
- **Expected Output**: `/resources` を含むルート一覧が出て、エラーなく終了する

## Troubleshooting
### `spotlessCheck` が失敗する
- **Cause**: コード整形が未適用
- **Solution**: `cd backend && ./gradlew spotlessApply`
### `pnpm format:check` が失敗する
- **Solution**: `cd frontend && pnpm format`
