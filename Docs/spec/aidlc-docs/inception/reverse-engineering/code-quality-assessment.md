# Code Quality Assessment

## Test Coverage
- **Overall**: 未計測（カバレッジの数値は取得していない）
- **Unit Tests**: frontend は Server Actions とレイアウト、リソース一覧の画面にテストがある。リソース詳細画面（`resources/[id]/page.tsx`）と予約申請フォームには対応するユニットテストがない
- **Integration Tests**: Playwright の E2E は `reservation-request.spec.ts` のみ。backend はコントローラ、サービスのテストがある

## Code Quality Indicators
- **Linting**: 設定済み（oxlint、Checkstyle）
- **Code Style**: oxfmt、Spotless で自動整形。CI の `format:check` で検証される
- **Documentation**: コメントと仕様書が整備されている

## Technical Debt
- `resources/[id]/page.tsx` の説明コメントに「カテゴリ 5 で実装予定」とあるが、予約ボタンは実装済み
- 空き照会の期間計算が `toISOString()`（UTC）を使うため、表示（`ja-JP`、ローカル時刻）とずれる。`new Date()` から `slice(0, 19)` で切り出している
- backend の `availability()` は、リソースの占有予約を全件取得してからメモリ上で期間を絞る

## Patterns and Anti-patterns
- **Good Patterns**: Server Actions による BFF、Zod による境界での検証、4 レイヤー構成
- **Anti-patterns**: 上記の UTC 計算
