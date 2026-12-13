# Technology Stack

## Programming Languages

- Java - 25 - バックエンド
- TypeScript - 5.9 - フロントエンド

## Frameworks

- Spring Boot - 4.0.6 - REST API、JPA、Security
- Next.js - 15.5 - App Router、Server Actions
- React - 19 - UI
- Tailwind CSS - 4 / shadcn/ui - スタイリング
- Zod - 3.25 - API レスポンスの検証

## Infrastructure

- PostgreSQL - 本番・ローカル DB（Flyway でマイグレーション）
- H2（PostgreSQL モード）- テスト DB（`ddl-auto: create-drop`、Flyway 無効）
- Cognito / cognito-local - 認証

## Build Tools

- Gradle（Kotlin DSL）、Spotless、Checkstyle
- pnpm、oxlint、oxfmt

## Testing Tools

- JUnit 5 + Mockito + spring-security-test - バックエンド
- Vitest + MSW - フロントエンド単体
- Playwright - E2E
