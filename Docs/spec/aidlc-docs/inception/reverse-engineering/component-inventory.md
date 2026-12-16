# Component Inventory

## Application Packages
- `backend` - Spring Boot の REST API（Java 58 ファイル）
- `frontend` - Next.js の UI と BFF（TS / TSX 55 ファイル）

## Infrastructure Packages
- `.devcontainer` - Docker Compose（frontend、postgres、localstack、cognito-local、docs）と devcontainer 設定
- `scripts` - Cognito の準備、seed、docs のビルド、E2E ワークフロー用

## Shared Packages
- なし（backend と frontend は独立。型は frontend の zod スキーマで別に定義）

## Documentation Packages
- `docs-next` - Docusaurus のドキュメントサイト（仕様の真実の源）
- `Docs/spec` - AI-DLC の状態ファイルと監査ログ

## Test Packages
- `backend/src/test` - Mockito 単体テストと H2 の結合テスト（`@Test` は 126 件）
- `frontend/tests/unit` - Vitest と MSW
- `frontend/tests/e2e` - Playwright（現状 1 spec）

## Total Count
- **Total Packages**: 8
- **Application**: 2
- **Infrastructure**: 2
- **Shared**: 0
- **Documentation**: 2
- **Test**: 2（アプリ内のテストディレクトリ）
