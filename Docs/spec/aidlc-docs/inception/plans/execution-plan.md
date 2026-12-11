# Execution Plan - resource-list-filter

## Detailed Analysis Summary
- **Change Type**: 既存機能の拡張（Brownfield）
- **Risk Level**: Low（DB 変更なし、既存の検索経路の拡張）
- **Rollback**: 容易（コードのみ）

## Workflow Visualization

```mermaid
flowchart TD
    WD["Workspace Detection - 完了"] --> RE["Reverse Engineering - 完了"]
    RE --> RA["Requirements Analysis - 完了"]
    RA --> WP["Workflow Planning - 承認待ち"]
    WP --> CG["Code Generation"]
    CG --> BT["Build and Test"]
    BT --> OPS["Operations - CI"]
```

## Phases to Execute
- [x] Workspace Detection
- [x] Reverse Engineering
- [x] Requirements Analysis（Minimal）
- [ ] User Stories - SKIP（単一ペルソナの小拡張）
- [x] Workflow Planning
- [ ] Application Design - SKIP（新コンポーネントなし）
- [ ] Units Generation - SKIP（単一ユニット）
- [ ] Functional Design - SKIP（新データモデルなし。判断は要件で確定済み）
- [ ] NFR Requirements / NFR Design - SKIP（拡張機能は全て無効、性能要件の追加なし）
- [ ] Infrastructure Design - SKIP（インフラ変更なし）
- [ ] Code Generation - EXECUTE（単一ユニット：keyword-search の縦切り）
- [ ] Build and Test - EXECUTE

## Code Generation の予定（詳細計画は次ステージで承認を取る）
0. `/update-spec` で `api-spec.md` と `screen-spec.md` を先に更新（Spec-first）
1. BE: `ResourceSpecifications` 追加、`ResourceRepository` に `JpaSpecificationExecutor`、`ResourceService` / `ResourceController` に `keyword` を通す
2. BE テスト: `ResourceServiceTest` / `ResourceControllerTest`
3. FE: `ResourceFilterForm` / `page.tsx` / `server/actions/resources.ts`、Action のテスト
4. lint・format・テスト実行

## Success Criteria
課題シートの受入条件 6 項目と、要件書の追加条件を満たし、BE/FE の lint・テストが通ること。
