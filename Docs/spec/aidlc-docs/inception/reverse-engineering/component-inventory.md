# Component Inventory

## Application Packages
- backend - Spring Boot API
- frontend - Next.js（BFF + UI）

## Infrastructure Packages
- .devcontainer - Docker Compose（postgres / cognito-local / localstack / docs）

## Shared Packages
- なし

## Test Packages
- backend/src/test - JUnit 5 + H2 + Mockito（`BaseControllerTest`、`@WithMockAdmin` 等）
- frontend/tests - Vitest + MSW + Testing Library / Playwright

## Total Count
- **Total Packages**: 4
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 2（各アプリ内）
