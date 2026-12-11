# Component Inventory

## Application Packages
- backend - Spring Boot API
- frontend - Next.js BFF + UI

## Infrastructure Packages
- .devcontainer - Docker Compose（PostgreSQL・cognito-local 等）

## Shared Packages
- なし

## Test Packages
- backend/src/test（JUnit 5 + H2 + Mockito、`support/` に `@WithMockAdmin` 等）
- frontend/tests/unit（Vitest + MSW）、frontend/tests/e2e（Playwright）

## Other
- docs-next（Docusaurus）、ops-note（静的 HTML）

## Total Count
- **Total Packages**: 5（backend / frontend / docs-next / ops-note / .devcontainer）
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 2（各アプリ内）
