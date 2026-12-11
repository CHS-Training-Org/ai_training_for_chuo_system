# Code Quality Assessment

## Test Coverage
- **Overall**: Fair（一覧の絞り込みは `ResourceServiceTest.list_*` 4 件と Controller テストあり。FE は `listResourcesAction` のテストのみ）
- **Unit Tests**: BE あり / FE は Action のみ（`ResourceFilterForm` のテストなし）
- **Integration Tests**: Controller テストあり

## Code Quality Indicators
- **Linting**: 設定済み（Spotless・Checkstyle / oxlint・oxfmt）
- **Code Style**: 一貫している
- **Documentation**: Javadoc・コメントが充実

## Technical Debt
- `ResourceRepository` は category × isActive × paging の組み合わせごとにメソッドが増える作りで、検索条件を足すと爆発する（keyword 追加の設計論点）。
- `ResourceFilterForm` の `useCallback` 依存配列に未使用の `searchParams` が入っている（軽微）。

## Patterns and Anti-patterns
- **Good Patterns**: 4 層分離、Server Component 優先
- **Anti-patterns**: 上記の派生クエリの組み合わせ増殖
