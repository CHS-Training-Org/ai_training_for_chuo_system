# Execution Plan（csv-export）

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single feature across 2 components（backend と frontend の縦切り 1 本）
- **Primary Changes**: BE に帳票 API（Controller・Service・CSV 整形・Repository クエリ）を新設。FE に `/admin/reports` と BFF の Route Handler を新設
- **Related Components**: `docs-next/docs/spec/`（api-spec / screen-spec / requirements）、`backend/build.gradle.kts`（jqwik）、`nav-items.ts`

### Change Impact Assessment
- **User-facing changes**: Yes - 管理者向けの新ページ `/admin/reports` とサイドナビ項目
- **Structural changes**: No - 既存の 4 レイヤーと BFF 構成の中に収まる
- **Data model changes**: No - DB スキーマ変更なし（Flyway 追加なし）
- **API changes**: Yes - `GET /api/reports/reservations/csv` を追加（既存 API は変更なし）
- **NFR impact**: Yes - ストリーミング出力、LAZY 関連のトランザクション、CSV インジェクション対策

### Component Relationships
- **Primary Component**: backend（presentation / application / domain）
- **Supporting Components**: frontend（Route Handler・ページ・ナビ）、docs-next（spec）
- **Dependent Components**: frontend は backend の新エンドポイントに依存する
- **Change Type / Priority**: backend = Major / Critical、frontend = Major / Critical、spec = Minor / Critical（Spec-first）、build.gradle.kts = Minor / Important

### Risk Assessment
- **Risk Level**: Low（新規追加が中心。既存の挙動は変えない）
- **Rollback Complexity**: Easy（追加のみ。revert で戻せる）
- **Testing Complexity**: Moderate（ストリーミング、BOM・エスケープ、PBT、BFF 中継）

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
        NFRD["NFR Design<br/><b>SKIP</b>"]
        ID["Infrastructure Design<br/><b>SKIP</b>"]
        SPEC["update-spec<br/><b>EXECUTE</b>"]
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
    NFRA --> SPEC
    SPEC --> CG
    CG --> BT
    BT --> OPS
    OPS --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style AD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style FD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style SPEC fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style OPS fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style INCEPTION fill:#BBDEFB,stroke:#1565C0,stroke-width:3px,color:#000
    style CONSTRUCTION fill:#C8E6C9,stroke:#2E7D32,stroke-width:3px,color:#000
    style OPERATIONS fill:#FFF59D,stroke:#F57F17,stroke-width:3px,color:#000

    linkStyle default stroke:#333,stroke-width:2px
```

`update-spec` は AI-DLC のステージではなく、BookFlow の Spec-first の手順（`/update-spec`）。Code Generation より前に行う。

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIP)
  - **Rationale**: 利用者は ADMIN の 1 ロールだけ。要件定義書に受入条件があり、ストーリーで増える情報がない
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新規クラスは少数（Controller・Service・CSV 整形・Route Handler）で、既存の 4 レイヤーにそのまま収まる。メソッドの形は Functional Design で定める
- [ ] Units Generation - SKIP
  - **Rationale**: 縦切り 1 ユニット（`csv-export`）にまとめる。分割する利点がない

### CONSTRUCTION PHASE（ユニット: csv-export）
- [ ] Functional Design - EXECUTE
  - **Rationale**: 期間の半開区間、CSV のエスケープとインジェクション対策、ストリーミングとトランザクション（NFR-02）の設計を決める。PBT の対象となる性質もここで洗い出す（PBT-01）
- [ ] NFR Requirements - EXECUTE（軽量）
  - **Rationale**: PBT-09（jqwik の選定と `build.gradle.kts` への追加）と、ストリーミングの非機能の目標を記録する
- [ ] NFR Design - SKIP
  - **Rationale**: ストリーミングとトランザクションのパターンは Functional Design で扱う。独立した論理コンポーネントは増えない
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更なし（DB・Docker・クラウド資源の追加なし）
- [ ] update-spec（Spec-first） - EXECUTE
  - **Rationale**: `api-spec.md`・`screen-spec.md`・`requirements.md`（UC-09）を実装より先に更新する
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: BE・FE・テスト（PBT を含む）の実装
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: `./gradlew test` / `spotlessApply` / `checkstyleMain`、`pnpm test` / `lint` / `format:check`

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では PR 作成後の CI（CI Frontend / CI Backend）が相当

## Package Change Sequence
1. docs-next/spec - Spec-first
2. backend - 新 API（フロントエンドが依存する）
3. frontend - BFF とページ（BE の API 契約に依存）

## Estimated Timeline
- **Total Phases**: 実行 6 ステージ + update-spec（スキップ 5）
- **Estimated Duration**: 半日〜1 日（シートの推定どおり）

## Success Criteria
- **Primary Goal**: 管理者が絞り込んだ予約一覧を、Excel で文字化けしない CSV としてダウンロードできる
- **Key Deliverables**: 帳票 API、`/admin/reports`、BFF Route Handler、CSV 整形クラス、仕様書 3 件、テスト（単体・Controller・PBT・FE）
- **Quality Gates**: `./gradlew test` / `spotlessApply` / `checkstyleMain`、`pnpm test` / `lint` / `format:check`、PBT のシードのログ出力（PBT-08）
- **Integration Testing**: FE→BFF→BE の経路を、開発専用ロール別ログインで手動確認する
