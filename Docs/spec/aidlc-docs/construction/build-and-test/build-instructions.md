# Build Instructions

## Prerequisites
- **Build Tool**: backend は Gradle wrapper（Gradle 9.5.1、Java 25）、frontend は pnpm 11.5.0（Next.js 15）
- **Dependencies**: backend は `build.gradle.kts` の依存。frontend は `pnpm-lock.yaml` の依存
- **Environment Variables**: frontend は `frontend/.env.local`（`frontend/.env.local.example` から作成）。ビルドと単体テストの実行には、今回の環境でそのファイルが存在していた
- **System Requirements**: Gradle daemon のメモリが不足すると失敗することがある（案内は ADR-037 のメモリ不足時の記述を参照）

## Build Steps

### 1. backend のビルドとフォーマット
```bash
cd backend
./gradlew spotlessApply     # フォーマットを適用する（ファイルを書き換える）
./gradlew checkstyleMain    # 静的解析
./gradlew compileJava compileTestJava
```

### 2. frontend のビルドとフォーマット確認
```bash
cd frontend
pnpm format:check           # 検証のみ。書き換えるには pnpm format
pnpm lint
pnpm exec tsc --noEmit
pnpm build                  # Next.js の本番ビルド
```

### 3. 成功の確認
- backend：`BUILD SUCCESSFUL`。`checkstyleMain` の警告は 2 件で、どちらも既存の `ReservationRepository` の `findByResource_Id...`（メソッド名の下線）。今回追加したコードに起因する警告はない
- frontend：`pnpm build` が終了コード 0 で、`/resources` を含む全ルートが出力される

## Troubleshooting

### Gradle が `--offline` で依存を解決できない
- **Cause**: 依存がローカルのキャッシュにない
- **Solution**: `--offline` を外して実行する

### `spotlessApply` で差分が出た
- **Cause**: google-java-format の整形が、書いたコードと異なる
- **Solution**: 整形後のファイルをそのまま採用する（今回も、追加したコードが整形された）
