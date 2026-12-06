# Execution Plan

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component change（既存の一覧 API と一覧画面に条件を 1 つ足す）
- **Primary Changes**: `GET /api/resources` の `keyword` 対応、`ResourceFilterForm` の入力欄追加
- **Related Components**: backend（Controller / Service / Repository）、frontend（page / FilterForm / Server Action）、仕様 2 ファイル

### Change Impact Assessment
- **User-facing changes**: Yes - 一覧画面にキーワード入力欄が増える
- **Structural changes**: No
- **Data model changes**: No（テーブル・Flyway の変更なし）
- **API changes**: Yes - 任意のクエリパラメータ `keyword` を追加（後方互換）
- **NFR impact**: No

### Component Relationships
- **Primary Component**: backend の一覧取得（Controller → Service → Repository）
- **Dependent Components**: frontend の `listResourcesAction`（BFF）と一覧画面
- **Supporting Components**: テスト（`ResourceServiceTest` / `ResourceControllerTest` / `resources.test.ts` / MSW ハンドラ）

| Component | Change Type | Change Reason | Priority |
|---|---|---|---|
| backend Resource 一覧 | Minor | keyword 条件の追加 | Critical |
| frontend 一覧画面・Server Action | Minor | 入力欄と URL パラメータの伝搬 | Critical |
| spec（api-spec / screen-spec） | Minor | Spec-first | Critical |

### Risk Assessment
- **Risk Level**: Low
- **Rollback Complexity**: Easy
- **Testing Complexity**: Simple（from/to 併用経路と、特殊文字のエスケープに注意）

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"])

    subgraph INCEPTION["INCEPTION PHASE"]
        WD["Workspace Detection<br/><b>COMPLETED</b>"]
        RE["Reverse Engineering<br/><b>COMPLETED</b>"]
        RA["Requirements Analysis<br/><b>COMPLETED</b>"]
        US["User Stories<br/><b>SKIP</b>"]
        WP["Workflow Planning<br/><b>IN PROGRESS</b>"]
        AD["Application Design<br/><b>SKIP</b>"]
        UG["Units Generation<br/><b>SKIP</b>"]
    end

    subgraph CONSTRUCTION["CONSTRUCTION PHASE"]
        FD["Functional Design<br/><b>SKIP</b>"]
        NFRA["NFR Requirements<br/><b>SKIP</b>"]
        NFRD["NFR Design<br/><b>SKIP</b>"]
        ID["Infrastructure Design<br/><b>SKIP</b>"]
        CG["Code Generation<br/><b>EXECUTE</b>"]
        BT["Build and Test<br/><b>EXECUTE</b>"]
    end

    subgraph OPERATIONS["OPERATIONS PHASE"]
        OPS["Operations<br/><b>PLACEHOLDER</b>"]
    end

    Start --> WD
    WD --> RE
    RE --> RA
    RA --> WP
    WP --> CG
    CG --> BT
    BT --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style AD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style FD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style OPS fill:#FFF59D,stroke:#F9A825,stroke-width:2px,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    linkStyle default stroke:#333,stroke-width:2px
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIP)
  - **Rationale**: ペルソナは既存の利用者 1 種類で、要件に受入条件がすでにある
- [x] Workflow Planning (IN PROGRESS)
- [x] Application Design (SKIP)
  - **Rationale**: 新しいコンポーネントや層は作らず、既存の Controller / Service / Repository の範囲で完結する。Specification と `@Query` の比較は Code Generation の計画（Part 1）で決め、承認ゲートで確認する
- [x] Units Generation (SKIP)
  - **Rationale**: 縦切りの 1 ユニット（BE + FE + 仕様）で、分解は不要

### CONSTRUCTION PHASE
- [x] Functional Design (SKIP)
  - **Rationale**: データモデルの変更がなく、業務ルールは要件書の決定事項（trim・エスケープ・AND）で足りる
- [x] NFR Requirements (SKIP)
  - **Rationale**: 新しい性能・セキュリティ要件がない。既存の認可を変えない
- [x] NFR Design (SKIP)
  - **Rationale**: NFR Requirements を実行しないため
- [x] Infrastructure Design (SKIP)
  - **Rationale**: インフラの変更がない
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装計画（Part 1）の承認後に生成（Part 2）する。コードより先に `/update-spec` で `api-spec.md` / `screen-spec.md` を更新する手順を計画の先頭に入れる（Spec-first）
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: BE の `./gradlew test` `spotlessApply` `checkstyleMain`、FE の `pnpm lint` `pnpm format:check` `pnpm test` を確認する

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI（CI Frontend / CI Backend）が品質ゲートとして担う

## Package Change Sequence (Brownfield Only)

1. spec（`/update-spec`）
2. backend（Repository → Service → Controller、テスト）
3. frontend（Server Action → page → FilterForm、テスト）

BE を先にし、FE は確定した API に合わせる。

## Module Update Strategy
- **Update Approach**: Sequential
- **Critical Path**: spec → backend → frontend
- **Coordination Points**: `keyword` クエリパラメータの名前と trim / エスケープの責務（BE が最終防衛。FE は空欄のとき付与しない）
- **Testing Checkpoints**: BE テスト完了時、FE テスト完了時、最後に両方の lint とテスト

## Estimated Timeline
- **Total Phases**: 実行 3 ステージ（Workflow Planning、Code Generation、Build and Test）、スキップ 7
- **Estimated Duration**: 2〜3 時間（シートの推定工数どおり）

## Success Criteria
- **Primary Goal**: キーワードでリソース一覧を絞り込める
- **Key Deliverables**: 更新済みの仕様 2 ファイル、BE / FE の実装とテスト
- **Quality Gates**: 既存テストが pass、追加テストが pass、lint / format が通る、CI が通る
- **Integration Testing**: 一覧画面で keyword・カテゴリ・期間の組み合わせを手で確認する
