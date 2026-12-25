# Build Instructions - usage-statistics

- **作成日時**: 2026-12-21T08:45:37Z

## 前提
- **実行場所**: この文書のコマンドはすべて、リポジトリのルート（`/workspace`）から実行する。`cd backend` や `cd frontend` で作業ディレクトリを移さない。BE は `(cd backend && ...)`（カッコ内だけで移動し、実行後にルートへ戻る）、FE は `pnpm --dir frontend ...` で呼ぶ
- **ビルドツール**: BE は Gradle wrapper（Java 25）、FE は pnpm（Next.js 15）
- **追加の依存**: FE に `recharts@^3.11.3` を追加した（`pnpm --dir frontend install` で入る。`pnpm --dir frontend peers check` で React 19 との問題なし）
- **環境変数**: 既存のまま。`frontend/.env.local` が必要（ルートから `cp frontend/.env.local.example frontend/.env.local`）
- **DB**: スキーマ変更なし。Flyway のマイグレーションは追加していない

## ビルドの手順

### 1. 依存の取得
```bash
pnpm --dir frontend install
```

### 2. バックエンド
```bash
(cd backend && ./gradlew spotlessApply checkstyleMain test)   # 整形、Checkstyle、テスト
(cd backend && ./gradlew clean build)                         # jar の生成
```
- 期待する結果: `BUILD SUCCESSFUL`
- 成果物: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`
- 許容する警告: Checkstyle の警告（main は既存の派生クエリ名 2 件、test は既存の `メソッド名_条件_結果` 形式の `MethodName`）。ビルドは失敗しない

### 3. フロントエンド
```bash
pnpm --dir frontend lint
pnpm --dir frontend format:check
pnpm --dir frontend exec tsc --noEmit
pnpm --dir frontend build
```
- 期待する結果: すべて成功。`pnpm build` の表に `/admin/statistics` が出る
- 成果物: `frontend/.next/`

### 4. ドキュメントサイト
```bash
bash scripts/build-docs.sh
```
- 期待する結果: `Generated static files in "build"`。リンクやアンカーの切れがあると失敗する

## トラブルシューティング

### `pnpm build` で recharts の型エラーが出る
- 原因: `recharts` 2 系の型定義と食い違っている。`pnpm --dir frontend why recharts` で 3.x が入っているか確かめる
- 対処: `pnpm --dir frontend add recharts@^3.11.3`

### Gradle のテストが「UnregisteredUser」で 401 になる
- 原因: JWT の `sub` に対応するユーザーが users テーブルにない（テストのシードが足りない）
- 対処: 結合テストでは `WithMockAdmin` などの `sub`（`test-admin-sub` など）と同じ `cognito_sub` のユーザーを投入する
