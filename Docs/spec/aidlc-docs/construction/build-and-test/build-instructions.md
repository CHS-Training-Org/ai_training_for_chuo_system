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

### 4. ドキュメントサイト
```bash
bash scripts/build-docs.sh
```
docs コンテナの中でビルドされ、リンク・アンカーの破損があると失敗する。

### 5. 検証
- **Expected Output**: 各コマンドが終了コード 0 で終わる
- **Build Artifacts**: backend は `backend/build/`、docs は `docs-next/build/`（どちらも git 管理外）
- **Common Warnings**: `checkstyleMain` が `ReservationRepository` の `MethodName` 警告 2 件を出す（既存。ビルドは失敗しない）。`scripts/build-docs.sh` が `onBrokenMarkdownLinks` の非推奨警告を出す（既存）

## Troubleshooting

### docs コンテナが再起動を繰り返す（`npm ci` が `EUSAGE` で失敗）
- **Cause**: docs コンテナが `/workspace/docs-next/package-lock.json` を読めない状態になることがある（マウントの不整合が疑われる）。`scripts/build-docs.sh` は「container is restarting」で失敗する
- **Solution**: devcontainer の再ビルドや再起動で復帰することがある。`docker logs` で `npm error` の内容を確認する

### Gradle のコンパイルエラー
- **Cause**: `ResourceService.list` のシグネチャ変更（引数 `keyword` の追加）に追随していない呼び出しが残っている
- **Solution**: 呼び出し元（Controller、テスト）に `keyword` 引数を追加する
