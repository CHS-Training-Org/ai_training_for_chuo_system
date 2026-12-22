# Code Quality Assessment

## Test Coverage
- **Overall**: Fair（カバレッジ率は未計測）
- **Unit Tests**: backend は Service を Mockito で、frontend は Server Action と lib を Vitest で検証している。frontend のコンポーネントテストは、リソース一覧のフォームとページだけで、予約申請フォーム（`ReservationForm`）のテストはない。
- **Integration Tests**: backend は Controller の結合テスト（H2、`@WithMockMember` 等で認証）が一通りある。E2E は Playwright で、CI では実行されない。

## Code Quality Indicators
- **Linting**: 設定済み（oxlint、Checkstyle）。CI の Checkstyle は `checkstyleMain` のみで、テストコードは対象外。
- **Code Style**: 概ね一貫（Spotless と oxfmt で自動整形）
- **Documentation**: Good（Javadoc が丁寧。ADR と仕様書が `docs-next/` にある）

## Technical Debt
- `ReservationRepository` の `findByResource_IdAndStatusIn` など、アンダースコア付きのメソッド名で Checkstyle の `MethodName` 警告が出る（既存 2 件）。
- 重複判定のロジックが 2 か所にある（`ReservationService.checkConflict` と `ApprovalService.checkConflictExcludingSelf`）。`OCCUPIED_STATUSES` も、3 つの Service に重複して定義されている。
- `ReservationService` の Javadoc に、実装済みの機能の TODO（「カテゴリ 6 TODO」）が残っている（`ApprovalService` に実装済み）。
- `checkConflict` は、呼び出しのたびに、そのリソースの `PENDING` と `APPROVED` の予約を全件読み込み、メモリ上で判定する。件数が多い一括処理には向かない。
- H2 のテストは `create-drop` で Flyway が無効のため、マイグレーションの SQL と実スキーマの整合は検証されない。
- 時間帯の重複を防ぐ DB の制約がなく、アプリ層の排他（リソース行の悲観ロック）だけに依存している。
- 4 レイヤーのうち、application が presentation の DTO に直接依存している。

## Patterns and Anti-patterns
- **Good Patterns**: テスト命名規約 `methodName_condition_expectedBehavior`（ADR-018）、`@Nested` による分類、Spec-first 運用、BFF によるトークン保護、悲観ロックによる重複予約の直列化、`create` 全体が 1 トランザクションで例外時に全体がロールバックされる構造
- **Anti-patterns**: 同一の判定ロジックの二重実装、定数の重複定義（上記）
