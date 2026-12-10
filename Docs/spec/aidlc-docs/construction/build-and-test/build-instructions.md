# Build Instructions

## Prerequisites
- **Build Tool**: Gradle wrapper（Kotlin DSL、バックエンド）/ pnpm（フロントエンド）
- **Runtime**: Java 25、Node.js（`frontend/package.json` の engines に従う）
- **Environment Variables**: ビルドとテストには不要。起動するときだけ `frontend/.env.local` が要る（`cp frontend/.env.local.example frontend/.env.local`）
- **DB**: テストは H2（インメモリ、PostgreSQL モード）を使うので、PostgreSQL の起動は不要

## Build Steps

### 1. バックエンド
```bash
cd backend
./gradlew clean build        # コンパイル、テスト、Spotless 検査、Checkstyle、bootJar
```
- **Expected Output**: `BUILD SUCCESSFUL`
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`
- **Common Warnings**: Checkstyle の warning（`ReservationRepository` のメソッド名 2 件、テストの `methodName_condition_expectedBehavior` 形式の命名 155 件）。いずれも既存の規約に由来し、ビルドは失敗しない

### 2. フロントエンド
```bash
cd frontend
pnpm install
pnpm build
```
- **Expected Output**: ルート一覧が表示され、`/resources` が `ƒ`（動的）として出る
- **Build Artifacts**: `frontend/.next/`

### 3. ドキュメントサイト（仕様書を更新したとき）
```bash
bash scripts/build-docs.sh   # docs コンテナの中でビルドする。リンクやアンカーの破損があれば失敗する
```

## Troubleshooting

### `spotlessCheck` が失敗する
- **Cause**: 整形されていないコードがある
- **Solution**: `./gradlew spotlessApply` を実行してから再度ビルドする

### `pnpm format:check` が失敗する
- **Cause**: 整形されていないコードがある
- **Solution**: `pnpm format` を実行してから再度確認する
