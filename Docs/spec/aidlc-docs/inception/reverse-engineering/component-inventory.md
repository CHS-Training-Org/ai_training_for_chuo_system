# Component Inventory

## Application Packages
- backend - Spring Boot API（domain / application / presentation / infrastructure）
- frontend - Next.js（BFF + UI）

## Infrastructure Packages
- `.devcontainer/` - Docker Compose（PostgreSQL、cognito-local、docs）- 今回変更なし

## Shared Packages
- なし

## Test Packages
- `backend/src/test` - JUnit 5 + H2 + Mockito（Service テスト・MockMvc 結合テスト）
- `frontend/tests/unit` - Vitest + MSW
- `frontend/tests/e2e` - Playwright（resources 一覧の E2E は未整備）

## Documentation
- `docs-next` - Docusaurus。`docs/spec/` が真実の源

## Total Count
- **Total Packages**: 4（backend / frontend / docs-next / ops-note）
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 3 種（BE 単体・結合 / FE 単体 / E2E）
