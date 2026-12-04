# Execution Plan

## Detailed Analysis Summary

### Transformation Scope
- **Transformation Type**: Single component（リソース一覧の機能強化。backend と frontend の縦切り 1 本）
- **Primary Changes**: `GET /api/resources` に `keyword` を追加し、名称・説明への部分一致を、既存のフィルタと AND で効かせる。フロントエンドに入力欄を追加し、URL とバックエンドへ中継する
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`ResourceFilterForm.tsx`、`page.tsx`、`listResourcesAction`、`PaginationNav`（`query` の引き継ぎを確認）

### Change Impact Assessment
- **User-facing changes**: Yes。リソース一覧にキーワード入力欄が加わる
- **Structural changes**: No。4 レイヤーの構成は変えない。検索条件の組み立て部品を追加する程度
- **Data model changes**: No。スキーマ変更とマイグレーションはない
- **API changes**: Yes。`GET /api/resources` に任意パラメータ `keyword` を追加する（後方互換。未指定時は現状と同じ）
- **NFR impact**: No。部分一致はテーブル全体の走査になるが、想定する件数では支障がないと仮定している（実測していない）

### Component Relationships
- **Primary Component**: backend の一覧取得（`ResourceService.list`）
- **Dependent Components**: frontend の `/resources`（`listResourcesAction` 経由）
- **Supporting Components**: `docs-next/docs/spec/api-spec.md`、`screen-spec.md`（Spec-first で先に更新）

| コンポーネント | 変更の種類 | 理由 | 優先度 |
|---|---|---|---|
| backend（Controller、Service、Repository） | Minor | `keyword` の受け取りと絞り込み | Critical |
| frontend（Form、page、Action） | Minor | 入力欄と中継 | Critical |
| 仕様書 2 本 | Minor | Spec-first | Critical |

### Risk Assessment
- **Risk Level**: Low
- **Rollback Complexity**: Easy（DB を触らず、パラメータは任意）
- **Testing Complexity**: Simple

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"])
    WD["Workspace Detection - COMPLETED"]
    RE["Reverse Engineering - COMPLETED"]
    RA["Requirements Analysis - COMPLETED"]
    US["User Stories - SKIP"]
    WP["Workflow Planning - IN PROGRESS"]
    AD["Application Design - SKIP"]
    UG["Units Generation - SKIP"]
    FD["Functional Design - SKIP"]
    NFRA["NFR Requirements - SKIP"]
    NFRD["NFR Design - SKIP"]
    ID["Infrastructure Design - SKIP"]
    SPEC["Update Spec - EXECUTE"]
    CG["Code Generation - EXECUTE"]
    BT["Build and Test - EXECUTE"]
    OPS["Operations - PLACEHOLDER"]
    End(["Complete"])

    Start --> WD
    WD --> RE
    RE --> RA
    RA --> WP
    WP --> SPEC
    SPEC --> CG
    CG --> BT
    BT --> End

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style SPEC fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style AD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style FD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style OPS fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000

    linkStyle default stroke:#333,stroke-width:2px
```

### Text Alternative

```
INCEPTION   : Workspace Detection (done) -> Reverse Engineering (done) -> Requirements Analysis (done)
              -> Workflow Planning (in progress); User Stories / Application Design / Units Generation (skip)
SPEC-FIRST  : Update Spec (api-spec.md, screen-spec.md)  ... /update-spec
CONSTRUCTION: Code Generation (Part 1 plan -> approval -> Part 2 generation) -> Build and Test
              Functional Design / NFR Requirements / NFR Design / Infrastructure Design (skip)
OPERATIONS  : placeholder (CI Frontend / CI Backend が相当)
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [ ] User Stories - SKIP
  - **Rationale**: 単一の機能強化で、利用者の種類による違いがない。受入条件は要求シートにある
- [x] Execution Plan (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスがない。既存の Controller、Service、Repository の境界内の変更
- [ ] Units Generation - SKIP
  - **Rationale**: 単一ユニット（縦切り 1 本）。分割して並行で進める必要がない

### Spec-first（BookFlow 独自）
- [ ] Update Spec - EXECUTE
  - **Rationale**: コード生成より前に、`api-spec.md` と `screen-spec.md` を更新する（`dev-workflow.md` のステップ 4）。既存のテーブルと API の範囲で収まるため、この時点で書き切れる

### CONSTRUCTION PHASE
- [ ] Functional Design - SKIP
  - **Rationale**: 業務ルール（空白の除去、記号のエスケープ、AND 条件）は要件定義で確定済み。新しいデータモデルがない
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい非機能要件がない。拡張機能も適用しない
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更がない
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装が要る。バックエンドを先に、フロントエンドを後に実装する
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: ビルド、テスト、静的解析で受入条件を検証する

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI（`CI Frontend` / `CI Backend`）が相当する

## Package Change Sequence

1. **backend**：`keyword` の受け取りと絞り込み、ユニットテストの追加。API の契約を先に確定させる
2. **frontend**：`listResourcesAction`、`page.tsx`、`ResourceFilterForm.tsx`。backend の契約に依存する
3. 各手順の終わりに、動作確認とコードの確認を行う

## Estimated Timeline
- **Total Phases**: 実行 4 ステージ（Update Spec、Code Generation、Build and Test と、実行中の Workflow Planning）
- **Estimated Duration**: 2〜3 時間（要求シートの推定。この見積もりは検証していない）

## Success Criteria
- **Primary Goal**: 要求シートの受入条件 6 項目をすべて満たす
- **Key Deliverables**: 更新した仕様書 2 本、backend と frontend の実装、backend のユニットテスト
- **Quality Gates**: `./gradlew test`、`checkstyleMain`、`pnpm test`、`pnpm lint`、Spotless と oxfmt のフォーマット、CI の green

## 確認を取る箇所（学習者の指示）

- 計画の承認（このゲート）
- `/update-spec` で仕様書を書き換える前（変更内容を示す）
- Code Generation の Part 1（実装計画）の承認、Part 2（コード生成）に入る前
- コミットと push、PR 作成の前

## 計画段階で再確認する事項

- 実装方式は JPA の Specification（要件定義の決定 Q4）。Specification を使うと、既存の派生クエリのうちどれを置き換えるかを、Code Generation の計画で決める
- フロントエンドの自動テストを追加するか（受入条件にない。追加しない場合は既存テストを壊さないことだけを確認する）
