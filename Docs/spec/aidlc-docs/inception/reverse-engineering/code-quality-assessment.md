# Code Quality Assessment

> 範囲：リソース一覧の領域。カバレッジは計測していない。

## Test Coverage
- **Overall**: 未計測
- **Unit Tests**: `ResourceServiceTest` は Mockito でリポジトリを差し替えるため、クエリそのものは検証しない。一覧のテストは 4 件（メンバー、管理者、空きフィルタの除外、隣接予約の扱い）。
- **Integration Tests**: `ResourceControllerTest` が H2 上で実際のクエリを検証する。一覧のテストはカテゴリ指定のケースが見当たらない（確認した範囲）。

## Code Quality Indicators
- **Linting**: 設定済み（Checkstyle、oxlint）
- **Code Style**: 整形ツールで統一（Spotless、oxfmt）
- **Documentation**: Javadoc と仕様書が充実している

## Technical Debt
- `ResourceRepository` の派生クエリがロール、カテゴリ、ページの有無の組み合わせで増えている。検索条件を足すと、この方式のままでは増殖する。
- `ResourceFilterForm.tsx` の `defaultFrom?.replace("T", "T")` は無意味な置換（挙動に影響はない）。課題の範囲外。
- 同ファイルの `handleSubmit` が `useCallback` の依存配列に不要な `searchParams` を含む。課題の範囲外。
- 仕様書の要件 ID が重複しうる：課題シートの `RES-01` から `RES-04` と、`requirements.md` の UC-02 の `RES-01` から `RES-04` が同じ ID で別の内容。

## Patterns and Anti-patterns
- **Good Patterns**: 4 レイヤーの厳守、Controller が薄い、URL を状態の源にするフォーム。
- **Anti-patterns**: 上記の派生クエリの増殖。空きフィルタ時の全件取得は、リソース数が増えると効率が落ちる（今回の課題の範囲外）。
