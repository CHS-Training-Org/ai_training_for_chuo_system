# Technology Stack

出典は `CLAUDE.md` の技術スタック表。バージョンの細目は本課題に影響しないため、`build.gradle.kts` と `package.json` の確認は Code Generation で必要になった時点で行う。

## Programming Languages

- Java 25 - backend
- TypeScript - frontend

## Frameworks

- Spring Boot 4.0 / Spring Data JPA / Spring Security - バックエンド
- Next.js 15（App Router）/ React 19 / Tailwind CSS v4 / shadcn/ui - フロントエンド
- React Hook Form + Zod - フォームと検証

## Infrastructure

- PostgreSQL、Flyway、cognito-local（ローカル）

## Build Tools

- Gradle wrapper、pnpm

## Testing Tools

- バックエンド: JUnit 5、Mockito、H2
- フロントエンド: Vitest、MSW、Playwright
- Lint/Format: Spotless + Checkstyle、oxlint + oxfmt
