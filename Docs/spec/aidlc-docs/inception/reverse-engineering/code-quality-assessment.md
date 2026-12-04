# Code Quality Assessment

## Test Coverage
- **Overall**: 未計測（カバレッジ測定は本調査で実行していない）
- **Unit Tests**: backend の `ResourceServiceTest`（Mockito）、frontend の `tests/unit/` に Server Action 用のテスト置き場あり
- **Integration Tests**: backend の `ResourceControllerTest`（一覧は member / admin、期間の重複・隣接、`from`/`to` の片方のみで 400 を確認）。frontend は Playwright の E2E（`reservation-request.spec.ts` ほか）

## Code Quality Indicators
- **Linting**: 設定あり（backend は Checkstyle と Spotless、frontend は oxlint と oxfmt）
- **Code Style**: 一貫している（Javadoc 付き、テスト命名は `methodName_condition_expectedBehavior`）
- **Documentation**: Good（コードに仕様書の参照が書かれている）

## Technical Debt
- `ResourceFilterForm.tsx`：`handleSubmit` の依存配列に未使用の `searchParams` がある。`defaultFrom?.replace("T", "T")` は何も置換しない
- `ResourceRepository`：ロールとカテゴリの組み合わせごとにメソッドがあり、条件の追加で数が増える構造
- `ResourceService.listWithAvailabilityFilter`：期間指定時は全件を読み込んで Java で除外し、手動でページングする（リソース数が増えると負荷になる）。本課題の範囲外
- `ResourceService` が `presentation.dto` に依存している（4 レイヤーの方向に反する）。本課題の範囲外

## Patterns and Anti-patterns
- **Good Patterns**: 入力検証と業務ルールの分離、フィルタ状態を URL に持たせる設計、Spec-first
- **Anti-patterns**: 上記の技術的負債を参照
