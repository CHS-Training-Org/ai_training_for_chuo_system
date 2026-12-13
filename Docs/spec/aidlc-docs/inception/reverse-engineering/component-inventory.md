# Component Inventory

## Application Packages

- `frontend` - Next.js 画面と BFF
- `backend` - Spring Boot REST API

## Infrastructure Packages

- `.devcontainer` - Docker Compose（PostgreSQL、cognito-local、docs）
- `.github/workflows` - CI（backend / frontend / docs）

## Shared Packages

- なし（FE の型は `frontend/src/lib/types/api.ts` で Zod スキーマとして手書き）

## Test Packages

- `backend/src/test` - Unit（Mockito）/ Integration（MockMvc + H2）
- `frontend/tests/unit` - Unit（Vitest + MSW）
- `frontend/tests/e2e` - E2E（Playwright）

## Total Count

- **Total Packages**: 6
- **Application**: 2
- **Infrastructure**: 2
- **Shared**: 0
- **Test**: 3（パッケージ内のテストディレクトリとして数える）
