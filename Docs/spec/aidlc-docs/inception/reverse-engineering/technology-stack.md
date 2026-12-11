# Technology Stack

## Programming Languages
- TypeScript - 5.9 - frontend
- Java - 25 - backend

## Frameworks
- Next.js - 15（App Router、Turbopack で開発） - frontend
- React - 19 - frontend
- Tailwind CSS - 4 - スタイリング
- shadcn/ui（Radix UI） - UI コンポーネント
- React Hook Form + Zod - フォームと検証
- Better Auth - 認証クライアント
- Spring Boot - 4.0.6 - backend

## Infrastructure
- PostgreSQL - 本番・開発の DB
- Flyway - マイグレーション（`V001__create_initial_schema.sql`）

## Build Tools
- pnpm 11.5 - frontend
- Gradle（Kotlin DSL） - backend

## Testing Tools
- Vitest 3 + Testing Library + MSW - frontend ユニット
- Playwright - frontend E2E
- JUnit 5 + H2 + Mockito - backend

## Lint / Format
- oxlint、oxfmt - frontend
- Spotless（google-java-format）、Checkstyle - backend
