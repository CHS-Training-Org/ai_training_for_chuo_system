# Code Quality Assessment

## Test Coverage
- **Overall**: Fair
- **Unit Tests**: BE の `ResourceServiceTest`（`list_*` 4 本ほか）、FE の `resources.test.ts`（`listResourcesAction`）
- **Integration Tests**: BE の `ResourceControllerTest`。FE の E2E は resources 一覧向けなし

## Code Quality Indicators
- **Linting**: Spotless・Checkstyle（BE）、oxlint・oxfmt（FE）が設定済み
- **Code Style**: 一貫している
- **Documentation**: Javadoc あり

## Technical Debt
- `ResourceRepository` は条件の組み合わせごとに派生クエリが増える構造（カテゴリ有無 × ADMIN × ページ有無で 6 本 + findAll）。キーワードを足すと組み合わせが倍になる
- `ResourceFilterForm.tsx` の `handleSubmit` の依存配列に未使用の `searchParams` がある（今回の変更では触れない）
- `defaultFrom?.replace("T", "T")` は無意味な置換（同上）

## Patterns and Anti-patterns
- **Good Patterns**: 4 レイヤー、URL を状態とするフィルタ、テスト命名規約 `methodName_condition_expectedBehavior`（ADR-018）
- **Anti-patterns**: 上記の技術的負債
