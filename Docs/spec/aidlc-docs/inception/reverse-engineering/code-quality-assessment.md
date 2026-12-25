# Code Quality Assessment

## Test Coverage
- **Overall**: Fair〜Good（BE は Service の Mockito テストと Controller の H2 結合テスト、FE は Server Action とナビ・一部コンポーネントのテスト）
- **Unit Tests**: あり
- **Integration Tests**: Controller テスト（H2）あり。ロール別の 403 を検証する既存パターンあり

## Code Quality Indicators
- **Linting**: 設定済み（Spotless・Checkstyle / oxlint・oxfmt）
- **Code Style**: 一貫している
- **Documentation**: Javadoc とコメントが充実

## Technical Debt / 既存の不整合
- `screen-spec.md` の frontmatter と `spec/index.md` は「全 10 画面」と書いているが、画面一覧表は 11 行（`/reservations/{id}/edit` を含む）。本課題で画面を足すと総数表記を直す必要があり、既存の不整合もあわせて扱いを決める必要がある
- 集計に関する既存クエリは無い

## Patterns and Anti-patterns
- **Good Patterns**: 4 層分離、ADMIN 限定 API の `@PreAuthorize` と FE の `AdminLayout` の二重ガード
- **注意点（本課題の設計論点）**: 稼働時間（`end_at - start_at`）の計算は DB 方言に依存しやすい。テストは H2（PostgreSQL モード）、本番は PostgreSQL のため、両方で同じ結果になる方式を選ぶ必要がある
