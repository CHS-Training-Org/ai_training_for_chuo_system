# Component Inventory

## Application Packages

- `backend/` - Spring Boot API（domain / application / presentation / infrastructure の 4 レイヤー）
- `frontend/` - Next.js（BFF + UI）

## Infrastructure Packages

- `.devcontainer/` - Docker Compose（PostgreSQL、cognito-local、docs）

## Shared Packages

- なし

## Test Packages

- `backend/src/test/` - JUnit 5 + Mockito + H2（ユニットと Controller テスト）
- `frontend/tests/unit/` - Vitest + MSW
- `frontend/tests/e2e/` - Playwright

## Documentation

- `docs-next/` - Docusaurus。仕様は `docs-next/docs/spec/`

## Total Count

- **Total Packages**: 5（backend、frontend、.devcontainer、docs-next、テスト群は各パッケージ内）
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 各アプリ内
