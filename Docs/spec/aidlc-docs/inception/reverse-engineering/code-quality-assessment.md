# Code Quality Assessment

## Test Coverage
- **Overall**: Fair（カバレッジ率は未計測）
- **Unit Tests**: リソース関連は Service 17 件・Controller 21 件、FE は Server Action のテストあり
- **Integration Tests**: Controller テスト（MockMvc 相当）、Playwright E2E（予約申請のみ）

## Code Quality Indicators
- **Linting**: Configured（Spotless / Checkstyle / oxlint / oxfmt）
- **Code Style**: Consistent
- **Documentation**: Good（Javadoc・日本語コメント）

## Technical Debt
- from/to 指定時は全候補を取得し Java でフィルタ・手動ページネーションしている。keyword を足すと、この経路にも絞り込みを適用する必要がある
- Repository がページあり・なしの 2 系統の派生クエリを持つため、条件を足すとメソッドが組み合わせ的に増える（Specification 等の検討余地）

## Patterns and Anti-patterns
- **Good Patterns**: 4 レイヤー、DTO 分離、Spec-first
- **Anti-patterns**: 上記の派生クエリの組み合わせ爆発
