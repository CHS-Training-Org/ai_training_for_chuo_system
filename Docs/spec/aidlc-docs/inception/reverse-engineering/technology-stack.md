# Technology Stack

## Programming Languages
- Java - 25 - バックエンド
- TypeScript - 5.9 - フロントエンド

## Frameworks
- Spring Boot - 4.0.6 - API（Web、Data JPA、Validation、Security の OAuth2 Resource Server）
- Next.js - 15.5（App Router） - UI と BFF
- React - 19 - UI
- Tailwind CSS - 4 と shadcn/ui - スタイル
- React Hook Form と zod - フォームと検証（zod は 3.25）
- Zustand - クライアント状態（最小限）
- Better Auth - 認証クライアント

## Infrastructure
- PostgreSQL - 本番の DB
- Flyway - スキーマ移行
- Cognito（ローカルは cognito-local） - 認証

## Build Tools
- Gradle（Kotlin DSL、ラッパー） - バックエンド
- pnpm - フロントエンド
- Spotless（google-java-format 1.28.0）と Checkstyle 13.4.2 - バックエンドの整形と静的解析
- oxlint と oxfmt - フロントエンドの lint と整形

## Testing Tools
- JUnit 5、Mockito、Spring Boot Test、H2（PostgreSQL モード） - バックエンド
- Vitest 3.2、MSW 2.15 - フロントエンドのユニット
- Playwright 1.64 - E2E
- CI は `CI Backend`（test・spotlessCheck・checkstyleMain）と `CI Frontend`
