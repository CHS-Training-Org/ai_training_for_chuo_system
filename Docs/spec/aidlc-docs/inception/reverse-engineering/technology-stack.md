# Technology Stack

## Programming Languages
- Java 25 - backend
- TypeScript ^5.9.3 - frontend

## Frameworks
- Spring Boot 4.0.6 - backend（Web、Data JPA、OAuth2 Resource Server、Validation、Actuator）
- Next.js ^15.5.28（App Router）、React ^19.3.1 - frontend
- Tailwind CSS ^4.3.3、shadcn/ui（Radix UI） - スタイリングと UI
- React Hook Form ^7.91.0、zod ^3.25.76 - フォームと検証
- Zustand ^5.0.16 - クライアント状態
- Better Auth ^1.7.14 - 認証クライアント

## Infrastructure
- PostgreSQL（Flyway でマイグレーション。`flyway-core`、`flyway-database-postgresql`）
- Cognito（本番）、cognito-local（ローカル）

## Build Tools
- Gradle（Kotlin DSL、wrapper）、Spotless（google-java-format 1.28.0）、Checkstyle 13.4.2
- pnpm 11.5.0、oxlint ^1.90.0、oxfmt ^0.75.0

## Testing Tools
- JUnit 5、Mockito、Spring Security Test、H2（テスト専用）
- Vitest ^3.2.7、Testing Library、MSW ^2.15.0、Playwright ^1.64.1

## その他
- springdoc-openapi 3.0.1（API ドキュメント）、logstash-logback-encoder 8.0（構造化ログ）、Lombok 1.18.38
