# Code Quality Assessment

## Test Coverage
- **Overall**: Fair（カバレッジ率は未計測）
- **Unit Tests**: backend は Service を Mockito で、frontend は Server Action と lib を Vitest で検証している。frontend のコンポーネントと page の単体テストは無い。
- **Integration Tests**: backend は Controller の結合テスト（H2、`@WithMockMember` 等で認証）が一通りある。E2E は Playwright の 1 spec のみで、CI では実行されない。

## Code Quality Indicators
- **Linting**: 設定済み（oxlint、Checkstyle）。CI の Checkstyle は `checkstyleMain` のみで、テストコードは対象外。
- **Code Style**: 概ね一貫（Spotless と oxfmt で自動整形）
- **Documentation**: Good（Javadoc が丁寧。ADR と仕様書が `docs-next/` にある）

## Technical Debt
- `ReservationRepository` の `findByResource_IdAndStatusIn` など、アンダースコア付きのメソッド名で Checkstyle の `MethodName` 警告が出る（既存 2 件）。
- `ReservationService` と frontend の予約詳細ページに「カテゴリ 6 TODO」が残っている。`ApprovalService` 側で実装済みかは未確認。
- 空き確認は全件取得と Java 側の除外、手動ページングで、データ量が増えると拡張しづらい（Javadoc 上は意図的な設計）。
- `ResourceService` が presentation の DTO に直接依存し、`overlaps` を他の Service が静的に流用している。
- H2 は `create-drop` で Flyway が無効のため、V001 の SQL と実スキーマの整合は検証されない。

## Patterns and Anti-patterns
- **Good Patterns**: テスト命名規約 `methodName_condition_expectedBehavior`（ADR-018）、`@Nested` による分類、Spec-first 運用、BFF による トークン保護
- **Anti-patterns**: 条件の組み合わせごとに派生クエリメソッドを増やす作り（Page 版と List 版の 2 系統。キーワードのような条件を足すと増殖しやすい）
