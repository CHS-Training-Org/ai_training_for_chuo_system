# Build Instructions

変更は frontend のみ。backend のビルドは対象外（変更なし）。

## Prerequisites

- **Build Tool**: pnpm 11.5（Next.js 15、Turbopack で開発）
- **Dependencies**: `frontend/package.json` のとおり。今回の変更で依存は追加していない
- **Environment Variables**: `frontend/.env.local`（`frontend/.env.local.example` からコピー）
- **System Requirements**: DevContainer（Node.js、PostgreSQL、cognito-local、backend）

## Build Steps

### 1. Install Dependencies

```bash
cd frontend
pnpm install --frozen-lockfile
```

### 2. Verify Types and Style（ローカルでの確認）

```bash
cd frontend
pnpm exec tsc --noEmit   # 型チェック（エラー 0 が期待値）
pnpm lint                # oxlint（警告 0 が期待値）
pnpm format:check        # oxfmt（指摘 0 が期待値）
```

### 3. Production Build（CI が実行する）

```bash
cd frontend
pnpm build
```

- **ローカルでは実行しない。** `pnpm build` は、動作中の `next dev` が使う `.next` を壊し、画面が 500 になる。
- 本番ビルドは PR 作成後の `CI Frontend`（`pnpm install`、`pnpm lint`、`pnpm format:check`、`pnpm build`、`pnpm test`）が実行する。

## Troubleshooting

### `pnpm format:check` が失敗する
- **Cause**: 整形されていないファイルがある
- **Solution**: 対象ファイルに `pnpm exec oxfmt <ファイル>` をかけ、再度 `pnpm format:check` を実行する

### `pnpm exec tsc --noEmit` が失敗する
- **Cause**: 型の不整合（API の型は `frontend/src/lib/types/api.ts` の Zod スキーマから導く）
- **Solution**: エラーのファイルと行を確認し、型を合わせる
