# Execution Plan

## Detailed Analysis Summary

### Transformation Scope
- **Transformation Type**: 既存コンポーネント内の機能拡張
- **Primary Changes**: 一覧 API に `keyword` を追加し、フィルタフォームに入力欄を追加する
- **Related Components**: backend（presentation / application / domain）、frontend（page / form / server action）、仕様書

### Change Impact Assessment
- **User-facing changes**: Yes（キーワード入力欄）
- **Structural changes**: No（Specification の導入のみ）
- **Data model changes**: No
- **API changes**: Yes（任意パラメータの追加。後方互換）
- **NFR impact**: No

### Component Relationships
- **Primary**: backend の ResourceService / ResourceRepository
- **Dependent**: frontend の一覧画面。管理画面と予約申請画面は同じ Server Action を使うが keyword を渡さない
- **Supporting**: api-spec.md、screen-spec.md、テスト

### Risk Assessment
- **Risk Level**: Low（任意パラメータの追加。ただし一覧取得の 2 経路を書き換えるため、既存の絞り込みの回帰に注意）
- **Rollback Complexity**: Easy（DB 変更なし）
- **Testing Complexity**: Simple（H2 に加え実 PostgreSQL で確認）

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"]) --> WD["Workspace Detection<br/>COMPLETED"]
    WD --> RE["Reverse Engineering<br/>COMPLETED"]
    RE --> RA["Requirements Analysis<br/>COMPLETED"]
    RA --> WP["Workflow Planning<br/>IN PROGRESS"]
    WP --> CG["Code Generation<br/>EXECUTE"]
    CG --> BT["Build and Test<br/>EXECUTE"]
    BT --> End(["Complete"])
    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
```

Text: Workspace Detection -> Reverse Engineering -> Requirements Analysis -> Workflow Planning -> Code Generation -> Build and Test

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIPPED: 学習者が省略を選択)
- [x] Workflow Planning (COMPLETED)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスがない
- [ ] Units Generation - SKIP
  - **Rationale**: API 変更と 2 パッケージの変更はあるが、縦切り 1 単位で分割不要

### CONSTRUCTION PHASE（ユニットは resource-list-filter の 1 つ）
- [ ] Functional Design - SKIP
  - **Rationale**: 業務ルールは requirements.md の RES-01〜07 で定義済み
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい非機能要件や技術選定がない
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実施しない
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラ変更がない
- [x] Code Generation - EXECUTE
- [x] Build and Test - EXECUTE

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER（CI で代替）

## Package Change Sequence
1. 仕様（`/update-spec` で api-spec.md と screen-spec.md。Code Generation より前）
2. backend（API の追加とテスト）
3. frontend（API を使う側とテスト）

## Estimated Timeline
- 実行ステージは Code Generation と Build and Test の 2 つ
- 所要時間は承認待ちとテスト実行に左右されるため見積もらない

## Success Criteria
- **Primary Goal**: キーワードでリソースを絞り込める
- **Key Deliverables**: 仕様の更新、backend と frontend の実装、追加テスト
- **Quality Gates**: `./gradlew test spotlessCheck checkstyleMain`、`pnpm lint format:check build test`、受入条件 6 件と RES-05〜07 の確認、実 PostgreSQL での動作確認
- **Integration Testing**: 画面からの検索が API まで通ること
