# Build Instructions

## Prerequisites
- **Build Tool**: Gradle wrapper（backend、Java 25）、pnpm 11（frontend、Node）
- **Dependencies**: 依存は各ビルドツールが取得する（backend は Gradle のキャッシュ、frontend は `pnpm install` 済みの `node_modules`）
- **Environment Variables**: BE のテストは `application-test.yml`（H2 インメモリ）を使うため不要。アプリを起動するときは `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`（DevContainer の既定値）
- **System Requirements**: DevContainer（作業用コンテナ）

## Build Steps

### 1. Backend のコンパイル
```bash
cd backend
./gradlew compileJava compileTestJava
```

### 2. Frontend の型検査
```bash
cd frontend
pnpm exec tsc --noEmit
```

### 3. 静的チェック（ファイルを書き換えない確認コマンドだけを使う）
```bash
cd backend && ./gradlew spotlessCheck checkstyleMain
cd frontend && pnpm lint && pnpm format:check
```
整形の違反が出たら、`spotlessApply` と `pnpm format` は使わず、Edit で直す。

### 4. Verify Build Success
- **Expected Output**: Gradle が `BUILD SUCCESSFUL`、`tsc` が出力なしで終了コード 0
- **Build Artifacts**: なし（このユニットではデプロイ成果物を作らない。`pnpm build` は未実行）
- **Common Warnings**: `checkstyleMain` の既存の警告 2 件（`ReservationRepository` の `findByResource_IdAndStatusIn`、`findByResource_IdInAndStatusIn` の命名）。この課題では直さない

## Troubleshooting

### spotlessCheck が失敗する
- **Cause**: google-java-format の折り返しと、ソースの折り返しが違う（Javadoc の再折り返し、1 行に収まる式の改行など）
- **Solution**: `backend/build/spotless-clean/spotlessJava/` に整形後のファイルが出力されるので、ソースと `diff` で比べ、違う箇所を Edit で直す。日本語の文字も 1 文字として数えられる
