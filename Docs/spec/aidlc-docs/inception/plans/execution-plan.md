# Execution Plan

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component change（リソース一覧の絞り込み。FE と BE にまたがる縦切り 1 本）
- **Primary Changes**: `GET /api/resources` への `keyword` の追加と、`/resources` のフィルタフォームへの入力欄の追加
- **Related Components**: backend（`ResourceController`、`ResourceService`、`ResourceRepository`）、frontend（`resources/page.tsx`、`ResourceFilterForm.tsx`、`server/actions/resources.ts`）、spec（`api-spec.md`、`screen-spec.md`）

### Change Impact Assessment
- **User-facing changes**: Yes。リソース一覧にキーワード入力欄が加わり、0 件時の文言が変わる
- **Structural changes**: No。4 レイヤーの構成は変えない
- **Data model changes**: No。テーブル・カラム・マイグレーションの変更なし
- **API changes**: Yes。`GET /api/resources` に任意のクエリパラメータ `keyword` を追加する（後方互換）
- **NFR impact**: 軽微。キーワードの絞り込みは DB 側の条件で行う（NFR-02）。新しい NFR 要件は増えない

### Component Relationships (Brownfield Only)

```mermaid
flowchart LR
    SPEC["spec: api-spec と screen-spec"]
    BE["backend: ResourceController Service Repository"]
    FE["frontend: page ResourceFilterForm Server Action"]
    SPEC --> BE
    BE --> FE
```

- **Primary Component**: backend の `ResourceService` と `ResourceRepository`
- **Dependent Components**: frontend（`GET /api/resources` を呼ぶ）
- **Change Type と Priority**
  - spec: Minor、Critical（Spec-first のため最初）
  - backend: Minor、Critical
  - frontend: Minor、Important（backend の API に依存）

### Risk Assessment
- **Risk Level**: Low
- **Rollback Complexity**: Easy（任意パラメータの追加で、データ変更なし）
- **Testing Complexity**: Simple（Service の単体テスト、Controller の結合テスト、Server Action の単体テスト）

## Module Update Strategy

- **Update Approach**: Sequential（spec、backend、frontend の順）
- **Critical Path**: spec が先、次に backend。frontend は backend の API 仕様に依存する
- **Coordination Points**: `keyword` クエリパラメータの仕様（`api-spec.md` が真実の源）
- **Testing Checkpoints**: backend 完了時に backend のテスト、frontend 完了時に frontend のテスト、最後に Build and Test で全体を検証する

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
        FD["Functional Design<br/><b>EXECUTE</b>"]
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
    WP --> FD
    FD --> CG
    CG --> BT
    BT --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style FD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style AD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style OPS fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style INCEPTION fill:#BBDEFB,stroke:#1565C0,stroke-width:3px,color:#000
    style CONSTRUCTION fill:#C8E6C9,stroke:#2E7D32,stroke-width:3px,color:#000
    style OPERATIONS fill:#FFF59D,stroke:#F57F17,stroke-width:3px,color:#000
    linkStyle default stroke:#333,stroke-width:2px
```

### テキスト代替
```
INCEPTION:    Workspace Detection (完了) -> Reverse Engineering (完了) -> Requirements Analysis (完了)
              -> Workflow Planning (進行中)  [User Stories / Application Design / Units Generation は SKIP]
CONSTRUCTION: Functional Design (実行) -> Code Generation (実行) -> Build and Test (実行)
              [NFR Requirements / NFR Design / Infrastructure Design は SKIP]
OPERATIONS:   プレースホルダー（CI の品質ゲートで代替）
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [ ] User Stories - SKIP
  - **Rationale**: 利用者の役割は既存のまま（ペルソナの追加なし）。要件定義書に受入条件が揃っている単純な Enhancement
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスを作らず、既存の `ResourceService` と `ResourceRepository` の中の変更。検索条件の組み立て方（Specification か `@Query` か）は、次の Functional Design で扱う
- [ ] Units Generation - SKIP
  - **Rationale**: 作業単位は 1 つ（キーワード検索の縦切り）で、分割が不要

### CONSTRUCTION PHASE
- [ ] Functional Design - EXECUTE
  - **Rationale**: 検索条件の組み立て（部分一致、大文字小文字無視、`%` `_` `\` のリテラル扱い、AND 条件、空文字と空白の扱い）という業務ロジックの設計判断がある。Specification と `@Query` の比較もここで行う
- [ ] NFR Requirements - SKIP
  - **Rationale**: 既存の NFR（要件定義書の NFR-01〜06）で足りる。新しい性能・セキュリティ要件はない（拡張ルールも適用しない）
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更なし
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装が必要。着手前に `/update-spec` で `api-spec.md` と `screen-spec.md` を更新する（Spec-first）
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: ビルド、テスト、検証が必要

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI の品質ゲート（`CI Frontend`、`CI Backend`）で代替する

## Package Change Sequence (Brownfield Only)
1. spec（`api-spec.md`、`screen-spec.md`）: 仕様が真実の源のため、最初に更新する
2. backend: `keyword` の API を提供する
3. frontend: backend の API を呼ぶ画面を作る

## Estimated Timeline
- **Total Phases**: 3（INCEPTION、CONSTRUCTION、OPERATIONS（プレースホルダー））
- **Stages to Execute**: 残り 3（Functional Design、Code Generation、Build and Test）
- **Estimated Duration**: 課題シートの推定工数は 2〜3 時間

## Success Criteria
- **Primary Goal**: リソース一覧で、名称・説明のキーワード検索ができる
- **Key Deliverables**: 更新した仕様（2 ファイル）、backend と frontend の実装、単体テストと結合テスト
- **Quality Gates**: `./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check`、課題シートの受入条件の充足
