# Execution Plan: リソース一覧のキーワード検索

## Detailed Analysis Summary

### Transformation Scope
- **Transformation Type**: Single component（既存のリソース一覧機能の拡張。バックエンドとフロントエンドの縦切り 1 本）
- **Primary Changes**: `GET /api/resources` への `keyword` 追加と、`/resources` のフィルタフォームへのキーワード入力欄の追加
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`ResourceFilterForm.tsx`、`page.tsx`、`resources.ts`（Server Action）、MSW ハンドラ

### Change Impact Assessment
- **User-facing changes**: Yes。リソース一覧にキーワード入力欄が加わる
- **Structural changes**: No。4 レイヤーの境界は変えない
- **Data model changes**: No。DB スキーマとマイグレーションは変更しない
- **API changes**: Yes。`GET /api/resources` に任意のクエリパラメータ `keyword` を追加する（後方互換。未指定時は既存どおり）
- **NFR impact**: No。拡張（Security、Resiliency、PBT）は適用しない。`keyword` はバインドパラメータで渡す

### Component Relationships
- **Primary Component**: `ResourceService`（一覧の絞り込み）
- **Supporting Components**: `ResourceRepository`（`Specification` の実行）、`ResourceController`（`keyword` の受け取りと上限の検証）
- **Dependent Components**: `ResourceFilterForm.tsx`、`page.tsx`、`listResourcesAction`（`keyword` の受け渡し）
- **Shared Components**: `GET /api/resources` の仕様（`api-spec.md`）、`/resources` の画面仕様（`screen-spec.md`）

| コンポーネント | Change Type | Change Reason | Priority |
|---|---|---|---|
| `ResourceRepository` / `Specification` | Major | 検索条件の組み立て方式を派生クエリから変える | Critical |
| `ResourceService` | Major | 4 分岐を `Specification` に置き換え、`from`/`to` の経路にも `keyword` を渡す | Critical |
| `ResourceController` | Minor | `keyword` の受け取りと 100 文字の検証 | Important |
| `ResourceFilterForm.tsx` | Minor | キーワード入力欄の追加 | Important |
| `page.tsx`、`resources.ts` | Minor | `keyword` の受け渡し | Important |
| MSW ハンドラ、既存テスト | Minor | `keyword` に対応するテストの追加 | Important |

### Risk Assessment
- **Risk Level**: Low
- **Rollback Complexity**: Easy（DB 変更なし。`keyword` 未指定時の挙動は不変）
- **Testing Complexity**: Moderate（`ResourceService` の分岐を `Specification` へ置き換えるため、既存の category、管理者、`from`/`to` の組み合わせを回帰テストで守る必要がある）

## Module Update Strategy
- **Update Approach**: Sequential（縦切り 1 本として、仕様、バックエンド、フロントエンドの順に進める）
- **Critical Path**: `ResourceService` の `Specification` 化。フロントエンドはバックエンドの `keyword` に依存する
- **Coordination Points**: `GET /api/resources` の `keyword`（名前、上限、空白の扱いを、仕様書と実装で一致させる）
- **Testing Checkpoints**: バックエンド実装後にバックエンドのテスト、フロントエンド実装後に Vitest とビルド

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"])

    subgraph INCEPTION["INCEPTION PHASE"]
        WD["Workspace Detection<br/><b>COMPLETED</b>"]
        RE["Reverse Engineering<br/><b>COMPLETED</b>"]
        RA["Requirements Analysis<br/><b>COMPLETED</b>"]
        US["User Stories<br/><b>SKIP</b>"]
        WP["Workflow Planning<br/><b>COMPLETED</b>"]
        AD["Application Design<br/><b>SKIP</b>"]
        UG["Units Generation<br/><b>SKIP</b>"]
    end

    subgraph CONSTRUCTION["CONSTRUCTION PHASE"]
        FD["Functional Design<br/><b>SKIP</b>"]
        NFRA["NFR Requirements<br/><b>SKIP</b>"]
        NFRD["NFR Design<br/><b>SKIP</b>"]
        ID["Infrastructure Design<br/><b>SKIP</b>"]
        CG["Code Generation<br/>(Planning + Generation)<br/><b>EXECUTE</b>"]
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
    style INCEPTION fill:#BBDEFB,stroke:#1565C0,stroke-width:2px,color:#000
    style CONSTRUCTION fill:#C8E6C9,stroke:#2E7D32,stroke-width:2px,color:#000
    style OPERATIONS fill:#FFF9C4,stroke:#F9A825,stroke-width:2px,color:#000

    linkStyle default stroke:#333,stroke-width:2px
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIPPED)
  - **Rationale**: ペルソナは既存のロール（一般ユーザーと管理者）のままで、新しい利用者像は増えない。受入条件はシートに書かれている
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスは作らない。`Specification` は既存の `ResourceRepository` と `ResourceService` の境界の内側に置く実装上の選択で、方式は要件（Q6）で決まっている
- [ ] Units Generation - SKIP
  - **Rationale**: バックエンドとフロントエンドをまたぐ縦切り 1 本で、分解して並行に進める単位がない

### CONSTRUCTION PHASE
- [ ] Functional Design - SKIP
  - **Rationale**: データモデルの変更がない。業務ルール（空白の除去、全体を 1 パターン、エスケープ、100 文字、NULL の扱い）は `requirements.md` の FR-03 から FR-07 で確定している
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい NFR はない。拡張（Security、Resiliency、PBT）は No。バインドパラメータの使用は NFR-03 で要件に入っている
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更がない
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装が必要。着手の前に、`/update-spec` で `api-spec.md`、`screen-spec.md`、必要なら `requirements.md` を更新する（Spec-first）
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: バックエンドの `./gradlew test`、`spotlessApply`、`checkstyleMain`、フロントエンドの `pnpm test`、`pnpm lint`、`pnpm format:check` で検証する

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI（`CI Frontend`、`CI Backend`）が相当する

## Code Generation での実施順（案）
1. `/update-spec` で仕様書を更新する（`api-spec.md` の `keyword`、`screen-spec.md` のフォーム、必要なら `requirements.md`）
2. バックエンド：`Specification` の追加、`ResourceService` の分岐の置き換え、`ResourceController` の `keyword` と 100 文字の検証、ユニットテストの追加（空白、大文字小文字、`%` と `_`、NULL の `description`、`from`/`to` との AND、既存テストの維持）
3. フロントエンド：`ResourceFilterForm.tsx`、`page.tsx`、`listResourcesAction`、MSW ハンドラ、Vitest の追加
4. 検証コマンドの実行

## Estimated Timeline
- **Total Phases**: 実行 3 ステージ（Workflow Planning、Code Generation、Build and Test）。残りの条件付きステージはスキップ
- **Estimated Duration**: 2 から 3 時間（シートの推定工数）

## Success Criteria
- **Primary Goal**: リソース一覧をキーワードで絞り込める
- **Key Deliverables**: 更新した仕様書、`Specification` による検索、フォームのキーワード入力欄、追加したテスト
- **Quality Gates**: 既存テストの pass、追加ユニットテストの pass、lint とフォーマットの通過、受入条件 6 項目の充足
