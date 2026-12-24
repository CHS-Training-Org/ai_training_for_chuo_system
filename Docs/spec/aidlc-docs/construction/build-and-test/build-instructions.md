# Build Instructions

## Prerequisites

- JDK 25、Node.js 24、pnpm 11（devcontainer に含まれる）
- `frontend/.env.local`（画面を起動する場合）

## Build Steps

```bash
cd frontend && pnpm install --frozen-lockfile && pnpm build
cd ../backend && ./gradlew build
```

## Verify Build Success

`pnpm build` がルート一覧を出して終了し、Gradle が `BUILD SUCCESSFUL` を表示する。
