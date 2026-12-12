# Code Quality Assessment

## Test Coverage
- **Overall**: Fair。Service と Controller にテストがある
- **Unit Tests**: あり（Mockito）
- **Integration Tests**: Controller テスト（`BaseControllerTest`）

## Code Quality Indicators
- **Linting**: Spotless + Checkstyle（BE）、oxlint + oxfmt（FE）
- **Code Style**: 日本語 Javadoc で一貫
- **Documentation**: 良好

## Technical Debt
- 管理者向けの認可が Service 内の Role 比較と画面ガードに分散。`/api/reports/*` では `@PreAuthorize("hasRole('ADMIN')")` が使える（`@EnableMethodSecurity` 有効）
- `api-client.ts` は JSON 前提で、CSV（テキスト / バイナリ）取得の経路が無い

## Patterns and Anti-patterns
- Good: 4 レイヤー厳守、DTO の `from` ファクトリ
