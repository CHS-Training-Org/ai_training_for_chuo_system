# Code Quality Assessment

## Test Coverage

- **Overall**: Fair
- **Unit Tests**: `ResourceServiceTest` が一覧・詳細・空き照会・重複判定を網羅
- **Integration Tests**: `ResourceControllerTest` が一覧のロール差・from/to・検証エラーを網羅

## Code Quality Indicators

- **Linting**: Configured（Spotless + Checkstyle / oxlint + oxfmt）
- **Code Style**: Consistent（Javadoc・日本語コメントが密）
- **Documentation**: Good（仕様書と Javadoc の相互参照あり）

## Technical Debt

- `ResourceRepository` の派生クエリは条件の組み合わせごとにメソッドが増える。キーワード条件を同じ方式で足すとメソッド数が倍増する
- from/to 指定時は候補を全件取得して Java 側でページングしている（件数が増えると非効率。本課題の範囲外）
- `ResourceFilterForm.tsx` の作業中の変更に、整形の残骸（`{" "}`）がある
- 一覧の空結果メッセージ（`page.tsx`）は from/to の有無だけで文言を切り替えている。キーワードで 0 件のときの文言は未定義
- 部分一致に使う文字 `%` `_` `\` を利用者が入力した場合の扱い（ワイルドカードとして効くか、文字として検索するか）が未定義

## Patterns and Anti-patterns

- **Good Patterns**: Controller を薄く保ち業務ルールを Service に集約、DTO の静的ファクトリ
- **Anti-patterns**: 条件の組み合わせ爆発（上記）
