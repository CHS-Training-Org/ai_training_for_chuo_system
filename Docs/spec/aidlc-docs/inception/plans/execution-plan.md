# Execution Plan

対象: リソース一覧の検索・フィルタ追加（`docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)

- **Transformation Type**: Single component（既存のリソース一覧の経路を、バックエンドとフロントエンドの両側で拡張する縦切り 1 件）
- **Primary Changes**: `GET /api/resources` への `keyword` 追加（JPA Specification による条件の組み立て）、`ResourceFilterForm` へのキーワード入力欄の追加
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`ResourceFilterForm.tsx`、`resources/page.tsx`、`resources.ts`（Server Action）

### Change Impact Assessment

- **User-facing changes**: Yes。リソース一覧にキーワード入力欄が増える
- **Structural changes**: No。4 レイヤーのまま。`ResourceRepository` に `JpaSpecificationExecutor` を追加し、置き換えた派生クエリを整理する
- **Data model changes**: No。スキーマ変更なし、Flyway の追加なし
- **API changes**: Yes。`GET /api/resources` に任意の `keyword` を追加する（後方互換）
- **NFR impact**: No。拡張はすべて無効。検索はパラメータ化し、ネイティブクエリは使わない（要件の NFR 参照）

### Component Relationships (Brownfield Only)

- **Primary Component**: backend のリソース一覧の経路
- **Dependent Components**: frontend（Server Action 経由で `GET /api/resources` を呼ぶ）
- **Shared / Infrastructure / Supporting Components**: なし

| Component | Change Type | Change Reason | Priority |
|---|---|---|---|
| backend: ResourceRepository | Major（内部） | Specification 対応と派生クエリの整理 | Critical |
| backend: ResourceService | Major（内部） | `keyword` を両経路に通す。`list` のシグネチャ変更 | Critical |
| backend: ResourceController | Minor | `keyword` の受け取り | Critical |
| backend: ResourceServiceTest、ResourceControllerTest | Minor | モック設定と呼び出しの更新、検索テストの追加 | Critical |
| frontend: ResourceFilterForm、page、Server Action | Minor | 入力欄、パラメータの受け渡し | Important |
| frontend: Vitest（Server Action テスト、MSW） | Minor | `keyword` の受け渡しのテスト | Important |
| docs-next/docs/spec（requirements、api-spec、screen-spec） | Minor | Spec-first | Critical |

### Risk Assessment

- **Risk Level**: Low
- **Rollback Complexity**: Easy（スキーマ変更なしで、1 つの PR を戻せば元に戻る）
- **Testing Complexity**: Moderate。既存の `ResourceServiceTest` がモックしている派生クエリを置き換えるため、既存テストの書き換えが入る。H2 と PostgreSQL の差は、`lower()` と ESCAPE の使い方で吸収する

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
    style OPS fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style INCEPTION fill:#BBDEFB,stroke:#1565C0,stroke-width:3px,color:#000
    style CONSTRUCTION fill:#C8E6C9,stroke:#2E7D32,stroke-width:3px,color:#000
    style OPERATIONS fill:#FFF59D,stroke:#F57F17,stroke-width:3px,color:#000

    linkStyle default stroke:#333,stroke-width:2px
```

## Phases to Execute

### INCEPTION PHASE

- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIP)
  - **Rationale**: 利用者は一覧を見る全ロールで、ペルソナは 1 つ。受入条件はビジネス要求シートに揃っている。学習者も不要と判断した
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスはなく、既存の境界の中の変更である。条件を組み立てる Specification の補助クラスが増える程度で、設計ステージで決める論点はない（置き場所は Code Generation の計画で決める）
- [ ] Units Generation - SKIP
  - **Rationale**: 縦切り 1 件で、分解する単位は 1 つである。バックエンドからフロントエンドの順に進める点は Code Generation の計画に書く

### CONSTRUCTION PHASE

- [ ] Functional Design - SKIP
  - **Rationale**: 新しいデータモデルはなく、業務ルール（空白除去、エスケープ、AND 条件、null の `description`）は要件ドキュメントで確定済みである。実装方式も確認で決まった
- [ ] NFR Requirements - SKIP
  - **Rationale**: 性能、セキュリティ、スケーラビリティの新しい要件はなく、拡張も無効。`from` / `to` の全候補取得方式は既存のままで本課題の範囲外
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラ変更なし
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装とテストの追加が必要。計画（Part 1）を学習者が確認してから生成（Part 2）に進む
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: BE と FE の lint、ユニットテスト、ビルドの確認が必要

### OPERATIONS PHASE

- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI の品質ゲート（`CI Frontend` / `CI Backend`）が相当する

## Package Change Sequence (Brownfield Only)

BookFlow の運用ルール（Spec-first）に従い、仕様の更新を実装より先に行う。

1. **仕様の更新**（`/update-spec`、Code Generation より前）: `requirements.md`（RES-09 を追加）、`api-spec.md`、`screen-spec.md`
2. **backend**: Repository（Specification 対応）→ Service → Controller → ユニットテスト。フロントエンドが呼ぶ API の契約を先に固める
3. **frontend**: Server Action → page → `ResourceFilterForm` → Vitest（MSW を含む）
4. **検証**: コーディング規約の「コミット前に必ず通すこと」に従い、フォーマット → Lint → テストの順に実行する。必要に応じて `bash scripts/build-docs.sh`（仕様書の更新後にリンクを確認）
   - フロントエンド（`cd frontend`）: `pnpm format` → `pnpm lint` → `pnpm test`（CI は `pnpm format:check` で検証するため、`pnpm format` の実行漏れは CI で落ちる）
   - バックエンド（`cd backend`）: `./gradlew spotlessApply` → `./gradlew checkstyleMain` → `./gradlew test`

### Module Update Strategy

- **Update Approach**: Sequential（backend → frontend）
- **Critical Path**: backend の API 契約（`keyword`）
- **Coordination Points**: `GET /api/resources` の `keyword` パラメータ（任意・後方互換）
- **Testing Checkpoints**: backend の単体テストが通った時点、frontend の実装後（いずれもフォーマッタ、Lint、テストの順）

## Estimated Timeline

- **Total Stages**: 実行 2（Code Generation、Build and Test）に加え、実装前の仕様更新が 1 回
- **Estimated Duration**: 2〜3 時間（ビジネス要求シートの推定工数どおり）

## Success Criteria

- **Primary Goal**: リソース一覧でキーワード検索ができ、既存のフィルタと AND で動く
- **Key Deliverables**: 更新した仕様 3 ファイル、BE と FE の実装、BE の検索ロジックのユニットテスト、FE のテスト
- **Quality Gates**: フォーマッタ（FE: `pnpm format`、BE: `./gradlew spotlessApply`）を実行済みで、整形による差分が残っていない。既存の BE テストが pass、新しい検索テストが pass、Lint が通る、受入条件 6 項目を満たす
- **PR への申し送り**: 規約（派生クエリまたは JPQL）と ADR-012（Specification も優先対象）の記述の違いを、PR の任意メモで運営者に伝える
