# Code Quality Assessment

## Test Coverage
- **Overall**: Fair（リソース一覧は BE 単体・結合、FE の Server Action テストがある。カバレッジ率は未計測）
- **Unit Tests**: `ResourceServiceTest`（一覧・空き・重複判定）、`resources.test.ts`
- **Integration Tests**: `ResourceControllerTest`（H2）。FE の E2E に `/resources` 専用のものはない（予約申請のみ）

## Code Quality Indicators
- **Linting**: 設定済み（oxlint / Checkstyle）
- **Code Style**: 一貫（Spotless / oxfmt）
- **Documentation**: Javadoc・TSDoc とも充実

## Technical Debt
- `ResourceRepository` / `ResourceService` の一覧系メソッドが条件の組み合わせごとに増えている（条件追加のコストが大きい）
- 期間指定ありの一覧は全件取得して Java で絞る（件数が増えると非効率。本課題の範囲外）
- `ResourceFilterForm` の `handleSubmit` は `useCallback` の依存に未使用の `searchParams` を含む。`defaultFrom?.replace("T", "T")` も無効な置換（いずれも本課題の範囲外）

## Patterns and Anti-patterns
- **Good Patterns**: 4 レイヤー、Server Components 優先、URL の `searchParams` を状態の真実の源にする
- **Anti-patterns**: 上記の Technical Debt を参照
