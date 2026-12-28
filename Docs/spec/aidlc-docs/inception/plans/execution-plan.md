# Execution Plan: リソース一覧の検索・フィルタ追加

## Detailed Analysis Summary

### Transformation Scope
- **Transformation Type**: Single component（既存機能への任意パラメータの追加。アーキテクチャの変更なし）
- **Primary Changes**: `GET /api/resources` に `keyword` を追加し、`/resources` のフィルタフォームに入力欄を足す。
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`ResourceFilterForm.tsx`、`page.tsx`、`listResourcesAction`、仕様書 2 件。

### Change Impact Assessment
- **User-facing changes**: Yes。フィルタフォームにキーワード入力欄が増え、0 件のメッセージが変わる。
- **Structural changes**: No。4 レイヤーのまま。`ResourceRepository` が `JpaSpecificationExecutor` も継承する。
- **Data model changes**: No。スキーマと Flyway は変えない。
- **API changes**: Yes（後方互換）。任意の `keyword` を追加し、101 文字以上で 400 を返す。
- **NFR impact**: Yes（小）。キーワード指定時は索引が効かない全件走査。PBT の導入（jqwik の依存追加）。

### Component Relationships
- **Primary Component**: `backend`（`ResourceRepository`、`ResourceService`、`ResourceController`）
- **Infrastructure Components**: なし
- **Shared Components**: なし
- **Dependent Components**: `frontend`（`listResourcesAction` が呼び出し元）。`admin/resources/page.tsx` と `reservations/new/page.tsx` も同じ Action を呼ぶが、`keyword` は任意のため影響しない。
- **Supporting Components**: 仕様書（`api-spec.md`、`screen-spec.md`）、`build.gradle.kts`（jqwik の追加）

| 対象 | Change Type | Change Reason | Priority |
|------|-------------|---------------|----------|
| `backend` 一覧の経路 | Minor | 直接の依存 | Critical |
| `frontend` フォームと Action | Minor | 直接の依存 | Critical |
| 仕様書 2 件 | Minor | Spec-first | Critical |
| `build.gradle.kts` | Configuration-only | PBT-09 | Important |

### Risk Assessment
- **Risk Level**: Low。任意パラメータの追加で、未指定時の経路は既存のまま。
- **Rollback Complexity**: Easy
- **Testing Complexity**: Moderate。`Specification` は Mockito では検証できず、H2 上の実クエリが必要。PBT の導入も含む。

### 確定した設計判断
- 既存の一覧の経路（派生クエリ）は残し、`keyword` が指定されたときだけ `Specification` を使う。既存の一覧テスト 4 件は無修正で pass する。
- `keyword` 指定時の `Specification` は、カテゴリ、有効フラグ（ADMIN 以外）、キーワードを AND で組み立てる。ページあり（`findAll(spec, pageable)`）と、空き確認ありの全件取得（`findAll(spec)`）の両方で使う。
- 一覧の経路が 2 系統になる（`keyword` あり、なし）。カテゴリと有効フラグの条件が `Specification` 側と派生クエリ側の両方に現れるため、同じ結果になることをテストで確認する。

## Module Update Strategy

- **Update Approach**: Sequential（仕様書、バックエンド、フロントエンドの順）
- **Critical Path**: 仕様書の更新、次にバックエンドの API（フロントエンドは `keyword` を送るだけなので、API 契約が先に決まる必要がある）
- **Coordination Points**: `keyword` の名前、100 文字の上限、`400` のエラー形式（`VALIDATION_ERROR`）
- **Testing Checkpoints**: バックエンド完了時に `./gradlew test`、フロントエンド完了時に `pnpm test` と `pnpm lint`。最後に `CI Backend` と `CI Frontend` 相当を通す。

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
        FD["Functional Design<br/><b>EXECUTE</b>"]
        NFRA["NFR Requirements<br/><b>EXECUTE</b>"]
        NFRD["NFR Design<br/><b>EXECUTE</b>"]
        ID["Infrastructure Design<br/><b>SKIP</b>"]
        SPEC["Spec update with update-spec<br/><b>EXECUTE</b>"]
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
    FD --> NFRA
    NFRA --> NFRD
    NFRD --> SPEC
    SPEC --> CG
    CG --> BT
    BT --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style FD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style SPEC fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style AD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style OPS fill:#FFF59D,stroke:#F9A825,stroke-width:2px,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style INCEPTION fill:#BBDEFB,stroke:#1565C0
    style CONSTRUCTION fill:#C8E6C9,stroke:#2E7D32
    style OPERATIONS fill:#FFF59D,stroke:#F9A825

    linkStyle default stroke:#333,stroke-width:2px
```

「Spec update with update-spec」は、AI-DLC エンジンのステージではなく、BookFlow の Spec-first の手順（Code Generation より前に `/update-spec` で仕様書を更新する）を示す。

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [ ] User Stories - SKIP
  - **Rationale**: ペルソナが増えず、画面操作は入力欄 1 つの追加にとどまる。受入条件は課題シートと要件定義書にある。
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 既存コンポーネントの境界の内側の変更。新しい `Specification` と正規化の関数は、小さな追加で、設計ステージを分けるほどの構成要素ではない。配置は Functional Design で決める。
- [ ] Units Generation - SKIP
  - **Rationale**: 作業単位は課題シート 1 件（縦切り 1 つ）で、分割の必要がない。

### CONSTRUCTION PHASE（単位は 1 つ：`resource-keyword-search`）
- [ ] Functional Design - EXECUTE
  - **Rationale**: キーワードの正規化とエスケープの契約、`Specification` の AND 条件の組み立て、2 つの経路での結果の一致を、実装の前に決める。PBT のため、純粋関数の性質（`PBT-01` は助言、`PBT-02` の往復は適用の可否）もここで判断する。
- [ ] NFR Requirements - EXECUTE
  - **Rationale**: `PBT-09`（フレームワークの選定と依存の追加）が必須。jqwik と Spring Boot 4.0.6 の JUnit Platform の互換性を確認する。
- [ ] NFR Design - EXECUTE
  - **Rationale**: NFR Requirements を実行するため。シード値のログ出力と CI での実行（`PBT-08`）の方法を決める。小さく済ませる。
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更がない。
- [ ] 仕様書の更新（`/update-spec`）- EXECUTE
  - **Rationale**: Spec-first。`api-spec.md` と `screen-spec.md` を、実装より先に更新する（`requirements.md` と課題シートは更新しない）。
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装。バックエンド、フロントエンドの順。コード生成の計画を作り、承認を得てから実装する。
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: テスト、lint、整形の確認と、実行手順の整理。

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI の品質ゲートが相当する。

## 実装の範囲（Code Generation で作るもの）

バックエンド
- `ResourceRepository`：`JpaSpecificationExecutor<Resource>` を追加で継承する。
- 検索条件の `Specification` と、キーワードの正規化とエスケープの関数（置き場所は Functional Design で決める）。
- `ResourceService.list`：`keyword` を受け、あるときだけ `Specification` の経路を使う（ページあり、空き確認あり、の両方）。
- `ResourceController.list`：`keyword` を受け、100 文字を超えたら `ValidationException`。
- `build.gradle.kts`：jqwik を追加（`PBT-09`）。
- テスト：`ResourceServiceTest` にキーワードのユニットテスト、`ResourceControllerTest` に H2 上の検索の結合テスト、PBT のテスト（エスケープ）。

フロントエンド
- `ResourceFilterForm.tsx`：キーワード入力欄（`maxLength=100`）と `defaultKeyword`。
- `page.tsx`：`SearchParams` に `keyword`、Action へ渡す、フォームの初期値、0 件のメッセージ。
- `resources.ts`：`keyword` をクエリに載せる。
- `resources.test.ts`（必要なら MSW）：`keyword` がクエリに載ることを確認する。

仕様書
- `api-spec.md`、`screen-spec.md`（`requirements.md` と課題シートは更新しない）。

追従不要と判断したもの
- `agent-config-sync`（`.claude/` 配下を変えない）と `ops-note-sync`（カリキュラム、開発フロー、運用ガイドを変えない）の対象外。

## Estimated Timeline
- **Total Phases**: 実行するステージは 10 件。INCEPTION が 4 件（Workspace Detection、Reverse Engineering、Requirements Analysis、Workflow Planning。ここまでで完了）、CONSTRUCTION が 6 件（Functional Design、NFR Requirements、NFR Design、仕様書の更新、Code Generation、Build and Test）。省略は 4 件（User Stories、Application Design、Units Generation、Infrastructure Design）
- **Estimated Duration**: 課題シートの見積り（2〜3 時間）に、PBT の導入と設計ステージの承認ゲートを加えて、3〜4 時間程度（目安。実測ではない）

## Success Criteria
- **Primary Goal**: リソース一覧をキーワードで絞り込めること（要件 `KW-01` から `KW-07`）。
- **Key Deliverables**: 仕様書の更新、バックエンドとフロントエンドの実装、テスト（ユニット、結合、PBT）。
- **Quality Gates**: 既存のバックエンドテストが pass、`./gradlew spotlessCheck`・`checkstyleMain`、`pnpm lint`・`pnpm format:check`・`pnpm test` が通る。
- **Integration Testing**: `ResourceControllerTest` で、キーワードとカテゴリ、期間、ロールの組み合わせを確認する。
- **Operational Readiness**: 該当なし（監視やログの変更なし）。
