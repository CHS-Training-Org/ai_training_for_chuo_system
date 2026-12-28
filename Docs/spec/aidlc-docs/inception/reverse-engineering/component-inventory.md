# Component Inventory

## Application Packages
- `backend` - Spring Boot API
- `frontend` - Next.js（BFF + UI）

## Infrastructure Packages
- なし（`.devcontainer/` の Docker Compose のみ）

## Shared Packages
- なし（FE の型は `frontend/src/lib/types/api.ts` の Zod スキーマで BE の DTO と手で揃えている）

## Test Packages
- `backend/src/test`（JUnit 5 + Mockito + H2）、`frontend/tests/unit`（Vitest + MSW）、`frontend/tests/e2e`（Playwright）

## Total Count
- **Total Packages**: 2（アプリケーション）
- **Application**: 2
- **Infrastructure**: 0
- **Shared**: 0
- **Test**: 3 スイート（上記）
