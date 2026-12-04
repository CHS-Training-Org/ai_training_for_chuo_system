# Component Inventory

## Application Packages
- `backend/` - Spring Boot の REST API（Java 25、Gradle）
- `frontend/` - Next.js の UI と BFF（TypeScript、pnpm）

## Infrastructure Packages
- `.devcontainer/` - DevContainer と Docker Compose（ローカルサービス）。内容の詳細は本調査では未確認

## Shared Packages
- なし（FE と BE の型は共有しない。`ResourceResponseSchema` と `ResourceResponse` を手で揃えている）

## Test Packages
- `backend/src/test/` - JUnit 5、Mockito、H2（`application`、`presentation`、`support`）
- `frontend/tests/unit/` - Vitest、MSW
- `frontend/tests/e2e/` - Playwright

## Documentation（コードではない）
- `docs-next/` - Docusaurus。`docs/spec/` が仕様の真実の源

## Total Count
- **Total Packages**: 5（backend、frontend、.devcontainer、docs-next、テスト群は backend / frontend 内に含む）
- **Application**: 2
- **Infrastructure**: 1
- **Shared**: 0
- **Test**: 3（上記の 3 か所）
