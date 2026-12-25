# Code Quality Assessment

## Test Coverage
- **Overall**: 未計測
- **Unit Tests**: ResourceServiceTest（Mockito）、resources.test.ts（Vitest）
- **Integration Tests**: ResourceControllerTest（H2）。一覧のロール別・空き期間・400 を確認
- Mockito の単体テストだけでは DB 側の検索条件は検証できない

## Code Quality Indicators
- **Linting**: 設定あり。CI で lint / format / build / test（FE）、test / spotlessCheck / checkstyle（BE）を実行
- **Code Style**: 一貫
- **Documentation**: Javadoc / JSDoc と仕様書が整備されている

## 気づいた点（コードを読んだ範囲。実行では未確認）
- 一覧の並び順が指定されていない（ページ間の順序が保証されない。ソートは後続課題の範囲）
- テストは H2、本番は PostgreSQL。独自クエリは挙動差が出る可能性がある
- `ResourceFilterForm` の入力は `defaultValue`（非制御）。「リセット」後に入力欄の表示が残る可能性があり、要確認
