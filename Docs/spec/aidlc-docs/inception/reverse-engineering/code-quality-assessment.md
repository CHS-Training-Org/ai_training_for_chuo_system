# Code Quality Assessment

本課題の経路に絞った評価。リポジトリ全体の網羅的な評価ではない。

## Test Coverage

- **Overall**: 計測値は未取得（本課題の範囲では不要）
- **Unit Tests**: `ResourceServiceTest` に `list` 系（ロール別、空きフィルタ、隣接予約）がある。Mockito で `ResourceRepository` をモックしている
- **Integration Tests**: `ResourceControllerTest`（Controller 層）、Playwright E2E

## Code Quality Indicators

- **Linting**: Spotless + Checkstyle、oxlint + oxfmt が設定済み
- **Code Style**: 一貫している（Javadoc 日本語、レイヤー分離が明確）
- **Documentation**: Good（Javadoc と spec への参照がある）

## Technical Debt

- `ResourceRepository` の派生クエリがロール × カテゴリ × ページ有無の組み合わせで増えている。`keyword` を足す方法によっては、さらに倍増するか、構造の見直しが必要になる
- `ResourceFilterForm.tsx` の `useCallback` 依存配列に未使用の `searchParams` がある。`defaultFrom?.replace("T", "T")` は無意味な置換。本課題の範囲外のため触らない（変更するなら別途判断）
- 空きフィルタは全候補を取得して Java で除外する方式。リソース数が増えると非効率だが、本課題の範囲外

## Patterns and Anti-patterns

- **Good Patterns**: 4 レイヤーの分離、Controller での二重認可、`ResourceResponse.from` による変換
- **Anti-patterns**: 上記の派生クエリの増殖
