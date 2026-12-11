# Execution Plan: カレンダービュー（calendar-view）

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component（frontend のみ）
- **Primary Changes**: リソース詳細画面にカレンダー（週・月）を追加し、予約申請フォームに開始日時と終了日時の初期値を渡せるようにする
- **Related Components**: backend は変更しない（既存の `GET /api/resources/{id}/availability` を使うのみ）

### Change Impact Assessment
- **User-facing changes**: Yes。詳細画面にカレンダーが加わり、空き枠から予約申請フォームへ遷移できる
- **Structural changes**: No。既存の構成（Server Component と Server Action）の範囲内
- **Data model changes**: No
- **API changes**: No
- **NFR impact**: No（新しい性能要件、セキュリティ要件はない）

### Component Relationships (Brownfield Only)
- **Primary Component**: `frontend`
  - 変更: `resources/[id]/page.tsx`、`reservations/new/page.tsx`、`reservations/new/ReservationForm.tsx`
  - 新規（想定）: 日付計算の純粋関数、週表示、月表示、カレンダーの操作部
- **Dependent Components**: `backend` は API の提供側。変更なし（Change Type: なし）
- **Docs**: `docs-next/docs/spec/screen-spec.md`（Change Type: Minor）

### Risk Assessment
- **Risk Level**: Low
- **Rollback Complexity**: Easy
- **Testing Complexity**: Moderate（日付の境界、日曜始まりの週、月グリッド、半開区間の重なり、過去の枠）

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
        US2["Update Spec<br/><b>EXECUTE</b>"]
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
    WP --> US2
    US2 --> CG
    CG --> BT
    BT --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style US2 fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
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
- [-] User Stories - SKIP
  - **Rationale**: 単一画面の表示拡張で、利用者の役割も 1 種類。受入条件はビジネス要求シートで定義済み
- [x] Workflow Planning (IN PROGRESS)
- [-] Application Design - SKIP
  - **Rationale**: 既存の構成（Server Component、Server Action、shadcn/ui）の範囲で実装でき、新しいサービスや層は増えない。コンポーネントの分割は Code Generation の計画で決める
- [-] Units Generation - SKIP
  - **Rationale**: 変更は frontend の 1 単位に収まる。縦切りの単位は 1 つ

### CONSTRUCTION PHASE
- [ ] Update Spec - EXECUTE（BookFlow 独自の Spec-first）
  - **Rationale**: コード生成の前に `/update-spec` で `screen-spec.md` の `/resources/{id}` と `/reservations/new` の節を更新する。テーブルや API の変更はなく、`api-spec.md` と `er-diagram.md` は更新しない
- [-] Functional Design - SKIP
  - **Rationale**: データモデルの変更がない。業務ルール（過去の枠、無効リソース、半開区間、日曜始まり）は要件定義書で確定済み
- [-] NFR Requirements - SKIP
  - **Rationale**: 新しい性能・セキュリティ要件はない
- [-] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [-] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更はない
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 日付計算、週表示と月表示、URL クエリ連動、予約フォームの初期値、テストの実装
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: `pnpm test`、`pnpm lint`、`pnpm format:check` による検証

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI 品質ゲート（`CI Frontend`）が相当する

## Package Change Sequence (Brownfield Only)

1. `docs-next/docs/spec/screen-spec.md`（仕様の更新。コードより先）
2. `frontend`（日付計算 → 表示コンポーネント → ページの結線 → 予約フォームの初期値 → テスト）

`backend` は変更しない。

## Estimated Timeline
- **Total Stages**: 実行 3（Update Spec、Code Generation、Build and Test）、スキップ 7
- **Estimated Duration**: 4〜7 時間（カリキュラムの目安）

## Success Criteria
- **Primary Goal**: 詳細画面で週・月のカレンダーから空き枠を選び、予約申請フォームに日時を引き渡せる
- **Key Deliverables**: 更新した `screen-spec.md`、カレンダーの実装、予約フォームの初期値対応、Vitest のテスト
- **Quality Gates**: `pnpm test`、`pnpm lint`、`pnpm format:check` が通る。`requirements.md` の FR-01〜FR-09 と、シートの受入条件 6 項目を満たす
