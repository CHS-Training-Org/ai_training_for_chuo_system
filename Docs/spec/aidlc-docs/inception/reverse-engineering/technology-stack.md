# Technology Stack

## Programming Languages
- Java 25 - backend
- TypeScript - frontend

## Frameworks
- Spring Boot 4.0.6 - API / Spring Security OAuth2 Resource Server / Spring Data JPA
- Next.js ^15.5 + React ^19 - UI（Server Components 優先）
- Tailwind CSS v4、shadcn/ui

## Infrastructure
- PostgreSQL（Flyway: `V001__create_initial_schema.sql` のみ）、Cognito、Docker Compose

## Build Tools
- Gradle（Kotlin DSL）、pnpm

## Testing Tools
- JUnit 5 + H2 + Mockito、Vitest ^3 + MSW ^2、Playwright ^1.64
- Lint / Format: Spotless + Checkstyle（BE）、oxlint + oxfmt（FE）
