# Execution Plan

入力: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`、Reverse Engineering 成果物

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component（リソース一覧の機能拡張。アーキテクチャ変更なし）
- **Primary Changes**: `GET /api/resources` への `keyword` 追加（BE の Controller / Service / Repository）、一覧画面のキーワード入力欄（FE のフォーム・ページ・Server Action）
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`page.tsx`、`ResourceFilterForm.tsx`、`resources.ts`、既存テストと MSW ハンドラ、仕様書 3 本

### Change Impact Assessment
- **User-facing changes**: Yes - 一覧画面にキーワード入力欄が加わる
- **Structural changes**: No - 4 レイヤーのまま、新しいコンポーネントなし
- **Data model changes**: No - スキーマ変更・Flyway マイグレーションなし
- **API changes**: Yes - 任意のクエリパラメータ `keyword` の追加（後方互換）
- **NFR impact**: No - 専用インデックスなし。`LIKE '%…%'` の全件走査は件数が少ない前提で許容（NFR-3）

### Component Relationships
- **Primary Component**: backend の一覧取得（`ResourceService.list`）
- **Dependent Components**: frontend の `/resources`（Server Action 経由）
- **Supporting Components**: `ResourceServiceTest`、`ResourceControllerTest`、`resources.test.ts`、`handlers.ts`

| コンポーネント | Change Type | Change Reason | Priority |
|----------------|-------------|---------------|----------|
| `ResourceRepository` | Minor | `@Query` 2 本の追加（C-1） | Critical |
| `ResourceService` | Minor | `keyword` の正規化・エスケープと分岐 | Critical |
| `ResourceController` | Minor | `keyword` の受け取り | Critical |
| `resources.ts`（Server Action） | Minor | `keyword` をクエリに付与 | Critical |
| `page.tsx` | Minor | `keyword` の受け渡し | Critical |
| `ResourceFilterForm.tsx` | Minor | 入力欄と URL 組み立て（既存の不備には触れない） | Critical |
| BE / FE のテスト | Minor | 検索ロジックのテスト追加 | Important |

### Risk Assessment
- **Risk Level**: Low（互換性のある追加。ただし R-1 に未知の挙動がある）
- **Rollback Complexity**: Easy（スキーマ変更なし。コミットを戻せば元に戻る）
- **Testing Complexity**: Moderate（H2 では検出できない PostgreSQL 固有の型推論の問題があり、起動済みの DB での確認が要る）

## Module Update Strategy
- **Update Approach**: Sequential（縦切り 1 本。BE を先に完成させ、FE を載せる）
- **Critical Path**: BE の `keyword` 対応 → FE の Server Action とフォーム
- **Coordination Points**: クエリパラメータ名 `keyword` と、レスポンス形式の不変（NFR-1）
- **Testing Checkpoints**: BE の単体・結合テスト通過後に PostgreSQL で確認（R-1）、その後 FE のテストと lint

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
        CG["Code Generation<br/>Planning + Generation<br/><b>EXECUTE</b>"]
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

### Text Alternative

```
INCEPTION   : Workspace Detection (COMPLETED) -> Reverse Engineering (COMPLETED)
              -> Requirements Analysis (COMPLETED) -> User Stories (SKIP)
              -> Workflow Planning (IN PROGRESS) -> Application Design (SKIP)
              -> Units Generation (SKIP)
CONSTRUCTION: Functional Design (SKIP) / NFR Requirements (SKIP) / NFR Design (SKIP)
              / Infrastructure Design (SKIP) -> Code Generation (EXECUTE)
              -> Build and Test (EXECUTE)
OPERATIONS  : Operations (PLACEHOLDER。CI 品質ゲートが相当)
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [ ] User Stories - SKIP
  - **Rationale**: ユーザー像は 1 つで、ロールによる振る舞いの差もない（可視性の差は既存仕様のまま）。受入条件は課題シートと要件定義書にすでにある
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しいコンポーネントやサービスがない。変更は既存の境界の内側にあり、Repository の設計判断は要件の制約 C-1〜C-3 で確定済み
- [ ] Units Generation - SKIP
  - **Rationale**: 縦切り 1 本の単一ユニットで、分割の必要がない。API の追加は任意パラメータ 1 つだけの後方互換な変更

### CONSTRUCTION PHASE
- [ ] Functional Design - SKIP
  - **Rationale**: 新しいデータモデルがなく、業務ルール（正規化、エスケープ、AND 条件）は要件 FR-5〜FR-12 で記述済み
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい NFR がない。性能は NFR-3 で許容範囲を決めた
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラ変更がない
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装が必要。Part 1 で番号付きのステップと確認項目（R-1 の PostgreSQL での確認を含む）を計画し、承認後に実装する
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: BE・FE のテストと lint、起動済み DB での動作確認

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI（`CI Frontend` / `CI Backend`）が相当

## 仕様書の更新（`/update-spec`）の位置づけ

BookFlow の Spec-first により、Code Generation の前に `/update-spec` で次を更新する。

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`
- `docs-next/docs/spec/screen-spec.md` §`/resources`
- `docs-next/docs/spec/requirements.md` §UC-02（`RES-09`〜`RES-12`）

## Estimated Timeline
- **Total Phases**: 実行 3 ステージ（仕様更新、Code Generation、Build and Test）、スキップ 7 ステージ
- **Estimated Duration**: 2〜3 時間（課題シートの推定工数どおり）

## Success Criteria
- **Primary Goal**: キーワードで名称・説明を部分一致検索でき、既存フィルタと AND で組み合わせられる
- **Key Deliverables**: 仕様書 3 本の更新、BE の `keyword` 対応と単体・結合テスト、FE の入力欄と Server Action の対応
- **Quality Gates**: 既存の BE テストが pass、追加テストが pass、`pnpm lint` と `pnpm format:check`、`./gradlew spotlessCheck` と `checkstyleMain`、起動済み PostgreSQL での動作確認（R-1）。整形コマンド（`spotlessApply`、`pnpm format`）はファイルを書き換えるため使わず、確認は `spotlessCheck` と `format:check` で行い、違反があれば Edit で直す
