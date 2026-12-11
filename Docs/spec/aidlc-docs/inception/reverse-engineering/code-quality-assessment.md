# Code Quality Assessment

## Test Coverage
- **Overall**: Fair
- **Unit Tests**: Service / Specification のテストあり（`ReservationServiceTest`、`ResourceSpecificationsTest` 等）
- **Integration Tests**: Controller テスト（`BaseControllerTest` + `@WithMockAdmin` 等）あり

## Code Quality Indicators
- **Linting**: Spotless + Checkstyle（BE）、oxlint + oxfmt（FE）
- **Code Style**: Consistent
- **Documentation**: Good（Javadoc 充実）

## Technical Debt
- `ReservationController` は `@PreAuthorize` を使わず Service で権限を判定している（本課題の ADMIN 限定は新規コントローラ側で `@PreAuthorize` を使う前例あり）
- `api-client.ts` は JSON 専用で、CSV（テキスト／バイナリ）を扱えない

## Patterns and Anti-patterns
- **Good Patterns**: レイヤー分離、Specification 合成、DTO の record 化
- **Anti-patterns**: 特になし
