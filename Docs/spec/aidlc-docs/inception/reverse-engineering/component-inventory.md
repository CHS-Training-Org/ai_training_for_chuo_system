# Component Inventory

## Application Packages
- backend - Spring Boot API
- frontend - Next.js UI + BFF

## Infrastructure Packages
- `.devcontainer`（Docker Compose）

## Shared Packages
- なし（API 型は `frontend/src/lib/types/api.ts` の Zod スキーマで手動同期）

## Test Packages
- `backend/src/test`（JUnit 5 / H2 / Mockito）、`frontend/tests/unit`（Vitest + MSW）、`frontend/tests/e2e`（Playwright）

## Total Count
- **Total Packages**: 4
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 3（各アプリ内）
