# Build Instructions

## Prerequisites
- Java 25、Gradle wrapper、pnpm（依存はインストール済みであること）
- 起動確認には PostgreSQL と cognito-local（devcontainer のサービス）

## Build Steps
```bash
cd backend && ./gradlew spotlessCheck checkstyleMain
cd frontend && pnpm lint && pnpm format:check && pnpm build
```

## 起動
```bash
cd backend && ./gradlew bootRun
cd frontend && pnpm dev
```
