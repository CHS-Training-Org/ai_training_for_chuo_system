# Component Inventory

## Application Packages
- `backend` - Spring Boot の API（4 レイヤー）
- `frontend` - Next.js の UI と BFF

## Infrastructure Packages
- 該当なし（CDK・Terraform は確認していない）。ローカル用に `.devcontainer/docker-compose.yml` がある。

## Shared Packages
- 該当なし（`frontend` と `backend` の間で共有するパッケージはない）。

## Test Packages
- `backend/src/test` - JUnit 5、Mockito、H2（Unit と結合）
- `frontend/tests/unit` - Vitest、MSW
- `frontend/tests/e2e` - Playwright

## Documentation
- `docs-next` - Docusaurus のドキュメントサイト（仕様の真実の源は `docs-next/docs/spec/`）

## Total Count
- **Total Packages**: 4（`backend`、`frontend`、`docs-next`、`ops-note`）
- **Application**: 2
- **Infrastructure**: 0
- **Shared**: 0
- **Test**: 0（テストは各アプリ内にある）
