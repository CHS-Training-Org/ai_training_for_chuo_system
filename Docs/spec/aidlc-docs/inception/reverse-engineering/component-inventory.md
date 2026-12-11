# Component Inventory

## Application Packages
- `frontend` - Next.js アプリ（UI と BFF）
- `backend` - Spring Boot の REST API

## Infrastructure Packages
- `.devcontainer` - Docker Compose - ローカル開発環境（PostgreSQL、cognito-local、docs サービス等）

## Shared Packages
- なし

## Test Packages
- `frontend/tests/unit` - Vitest（ユニット）
- `frontend/tests/e2e` - Playwright（E2E）
- `backend/src/test` - JUnit 5（ユニットとコントローラテスト）

## Total Count
- **Total Packages**: 2
- **Application**: 2
- **Infrastructure**: 0（devcontainer を除く）
- **Shared**: 0
- **Test**: 0（各アプリ内に同居）
