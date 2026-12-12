# Component Inventory

## Application Packages
- backend - Spring Boot API
- frontend - Next.js BFF + UI

## Infrastructure Packages
- `.devcontainer` - Docker Compose

## Shared Packages
- なし

## Test Packages
- `backend/src/test`（JUnit 5 + H2、`BaseControllerTest`、`@WithMockAdmin|Approver|Member`）
- `frontend/tests/unit`（Vitest + MSW）、`frontend/tests/e2e`（Playwright）

## Total Count
- **Total Packages**: 2（アプリ）
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 2
