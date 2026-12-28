# Build Instructions

## 前提

- Java 25、Gradle wrapper、Node.js 24、pnpm
- テストとビルドに DB や Cognito は不要（バックエンドのテストは H2）

## 手順

```bash
cd backend && ./gradlew clean build -x test
cd frontend && pnpm install --frozen-lockfile && pnpm build
bash scripts/build-docs.sh   # docs コンテナが起動している場合
```

## 成功の確認

各コマンドが終了コード 0 で終わる。`checkstyleMain` は `ReservationRepository` の既存の警告 2 件を出す。

## うまくいかない場合

`build-docs.sh` が「コンテナが再起動中」で失敗するときは、`docker logs` で docs コンテナを確認する。2026-12-28 は、コンテナ内の `npm ci` が「`package-lock.json` が必要」というエラーで失敗していた（原因は未調査）。代わりに、リポジトリを作業用の場所に複製し、`docs-next` で `npm ci && npm run build` を実行した。
