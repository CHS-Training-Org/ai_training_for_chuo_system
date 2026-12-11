# Build Instructions

## Prerequisites

- **Build Tool**: Gradle wrapper（backend、Java 25）、pnpm（frontend）
- **Dependencies**: 初回は `./gradlew` と `pnpm install` が依存を取得する。devcontainer では導入済み
- **Environment Variables**: 自動テストとビルドには不要。ローカルで起動する場合のみ `frontend/.env.local`（`cp frontend/.env.local.example frontend/.env.local`）と、`DB_URL` などの接続情報（devcontainer の Docker Compose が設定する）
- **System Requirements**: Docker Compose 上の PostgreSQL（PostgreSQL での確認を行う場合のみ）

## Build Steps

### 1. Backend

```bash
cd backend
./gradlew spotlessApply     # フォーマット（コミット前に必ず）
./gradlew clean build       # spotlessCheck、checkstyle、test を含む
```

- **Expected Output**: `BUILD SUCCESSFUL`
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`（実行可能 JAR）、`bookflow-0.0.1-SNAPSHOT-plain.jar`
- **Common Warnings**: `checkstyleTest` の `MethodName` 警告（ADR-018 の `対象_条件_期待結果` 命名が既定のパターンに合わないため。既存テストにも出ており、ビルドは失敗しない）。JVM の `Sharing is only supported for boot loader classes` も無害

### 2. Frontend

```bash
cd frontend
pnpm format         # フォーマット（コミット前に必ず）
pnpm format:check   # CI と同じ検証
pnpm lint
pnpm build
```

- **Expected Output**: `Compiled successfully`、`/resources` が Dynamic（サーバーレンダリング）として表示される
- **Build Artifacts**: `frontend/.next/`（Git 管理外）

## Troubleshooting

### Build Fails with Compilation Errors（backend）

- **Cause**: `ResourceService.list` のシグネチャ変更（引数に `keyword` を追加）を、呼び出し側が反映していない
- **Solution**: `list(category, keyword, from, to, isAdmin, pageable)` の順で呼び出す。呼び出し元は `ResourceController` と `ResourceServiceTest`

### `pnpm format:check` が CI で失敗する

- **Cause**: コミット前に `pnpm format` を実行していない
- **Solution**: `pnpm format` を実行し、整形による差分をコミットに含める
