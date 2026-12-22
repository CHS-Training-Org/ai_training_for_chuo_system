# Component Inventory

## Application Packages
- `backend` - Spring Boot の REST API（Java 約 60 ファイル）
- `frontend` - Next.js の UI と BFF（TS / TSX 約 55 ファイル）

## Infrastructure Packages
- `.devcontainer` - Docker Compose（frontend、postgres、localstack、cognito-local、docs）と devcontainer 設定
- `scripts` - Cognito の準備、seed（`seed.sql`）、docs のビルド、E2E ワークフロー用

## Shared Packages
- なし（backend と frontend は独立。型は frontend の zod スキーマで別に定義）

## Documentation Packages
- `docs-next` - Docusaurus のドキュメントサイト（仕様の真実の源）
- `Docs/spec` - AI-DLC の状態ファイルと監査ログ

## Test Packages
- `backend/src/test` - Mockito 単体テストと H2 の結合テスト（`@Test` は 142 件。うち `ReservationServiceTest` 19 件、`ReservationControllerTest` 19 件）
- `frontend/tests/unit` - Vitest と MSW、コンポーネントテスト（リソース一覧のフォームとページ）
- `frontend/tests/e2e` - Playwright（`reservation-request.spec.ts` ほか。CI 対象外）

## Total Count
- **Total Packages**: 8
- **Application**: 2
- **Infrastructure**: 2
- **Shared**: 0
- **Documentation**: 2
- **Test**: 2（アプリ内のテストディレクトリ）
