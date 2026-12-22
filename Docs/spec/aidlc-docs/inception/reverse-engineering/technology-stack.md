# Technology Stack

## Programming Languages
- Java - 25 - backend
- TypeScript - ^5.9 - frontend

## Frameworks
- Spring Boot - 4.0.6 - REST API（web、data-jpa、validation、actuator、oauth2-resource-server）
- Spring Data JPA - Boot の BOM - 永続化（`@Transactional`、悲観ロック、`Specification`）
- Next.js - ^15.5 - App Router、BFF
- React - ^19.3 - UI
- Tailwind CSS - 4 - スタイル
- Radix UI と shadcn/ui 系コンポーネント - UI 部品
- React Hook Form と Zod - フォームと検証（予約申請フォームもこの構成）
- Zustand - クライアント状態（最小限）
- Better Auth - ^1.7 - 認証クライアント

## Infrastructure
- PostgreSQL 16 - 本番・開発の DB
- Flyway - マイグレーション（`V001__create_initial_schema.sql` の 1 本。命名は `V{3桁連番}__snake_case.sql`）
- Cognito（ローカルは cognito-local）- 認証
- Springdoc OpenAPI 3.0.1 - API ドキュメント

## Build Tools
- Gradle（Kotlin DSL）- backend
- pnpm 11.5 - frontend
- Spotless（google-java-format）と Checkstyle - backend の整形・静的検査
- oxlint と oxfmt - frontend の lint と整形

## Testing Tools
- JUnit 5、Mockito、H2（PostgreSQL モード。Flyway は無効で `ddl-auto: create-drop`）、spring-security-test - backend
- Vitest、Testing Library、MSW - frontend の単体テストとコンポーネントテスト
- Playwright - E2E
