# Execution Plan

対象: リソース一覧のキーワード検索（Issue #23、STEP-04）。入力は `requirements.md`（FR-01〜10、NFR-01〜07）と Reverse Engineering 成果物。

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component change（既存の `GET /api/resources` と `/resources` 画面への条件追加。アーキテクチャ・インフラの変更なし）
- **Primary Changes**: BE の一覧取得に `keyword` 条件を `Specification` で追加。FE のフォームに入力欄を追加し、Server Action から `keyword` を送る
- **Related Components**: `ResourceController`、`ResourceService`、`ResourceRepository`、`Resource`、`ResourceFilterForm`、`page.tsx`、`resources.ts`、`api-spec.md`、`screen-spec.md`

### Change Impact Assessment
- **User-facing changes**: Yes。`/resources` のフィルタフォームにキーワード入力欄が増える
- **Structural changes**: No。4 レイヤーと URL を状態とするフィルタの構造は変えない
- **Data model changes**: No。`resources` テーブルの変更・Flyway マイグレーションなし
- **API changes**: Yes（後方互換）。任意パラメータ `keyword` の追加。未指定時の動作は変わらない
- **NFR impact**: No。拡張機能（Security / Resiliency / PBT）は無効。新しい NFR 要件なし

### Component Relationships (Brownfield Only)
- **Primary Component**: backend（一覧取得）、frontend（`/resources`）
- **Infrastructure Components**: なし
- **Shared Components**: なし
- **Dependent Components**: frontend は backend の REST API に依存する。`keyword` は両方を同じ変更で足す（縦切り 1 ユニット）
- **Supporting Components**: `docs-next/docs/spec/`（真実の源。先に更新する）

| Component | Change Type | Change Reason | Change Priority |
|---|---|---|---|
| `api-spec.md`、`screen-spec.md` | Minor | Spec-first。実装より先に更新する | Critical |
| `ResourceController` / `ResourceService` / `Resource` 周辺（Specification） | Minor | `keyword` の受け取り、正規化、条件の組み立て | Critical |
| `ResourceFilterForm` / `page.tsx` / `resources.ts` | Minor | 入力欄、URL の受け渡し、API クエリへの付与 | Critical |
| `ResourceControllerTest` / `ResourceServiceTest` / `resources.test.ts` | Minor | 検索の意味の検証、経路の分岐と正規化、クエリへの付与 | Critical |
| `ResourceRepository` の既存派生クエリ 6 本 | なし | 残す（NFR-02） | - |

### Risk Assessment
- **Risk Level**: Low（読み取り専用、後方互換、DB 変更なし）
- **Rollback Complexity**: Easy（コミットの revert のみ）
- **Testing Complexity**: Moderate
  - 検索の意味は H2 の実 DB で検証するが、本番は PostgreSQL である。`LOWER` と `LIKE ... ESCAPE` はどちらでも使える標準的な構文だが、PostgreSQL での実行は自動テストの対象外になる。Build and Test で、ローカルの PostgreSQL（docker compose）を使った手動確認を手順に入れる
  - `from`/`to` 指定時の経路は Java 側でフィルタするため、`keyword` を渡し忘れると片方の経路だけ効かない。両経路のテストで防ぐ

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

### Text Alternative

```
Phase 1: INCEPTION
- Workspace Detection      : COMPLETED
- Reverse Engineering      : COMPLETED
- Requirements Analysis    : COMPLETED
- User Stories             : SKIP
- Workflow Planning        : IN PROGRESS
- Application Design       : SKIP
- Units Generation         : SKIP
Phase 2: CONSTRUCTION (1 unit)
- Functional Design        : EXECUTE
- NFR Requirements         : SKIP
- NFR Design               : SKIP
- Infrastructure Design    : SKIP
- Code Generation          : EXECUTE (spec-first -> BE -> FE)
- Build and Test           : EXECUTE
Phase 3: OPERATIONS
- Operations               : PLACEHOLDER (CI の品質ゲートで代替)
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIPPED)
  - **Rationale**: ユーザーの判断。全ロール共通の単一ペルソナで、受入条件はシートにあり、曖昧点は確認質問で解消済み
- [x] Execution Plan (IN PROGRESS)
- [ ] Application Design - SKIP
  - **Rationale**: 新しい Service・Controller は作らない。既存の `ResourceService` の内側の変更で、コンポーネント境界は変わらない。`Specification` の置き場所は次の設計ステージ（Functional Design）で決める
- [ ] Units Generation - SKIP
  - **Rationale**: 作業単位は縦切り 1 ユニット（BE と FE を同じ変更に含める、Issue #23 に対応）。分解する必要がない。以降のユニット名は `resource-list-keyword-search` とする

### CONSTRUCTION PHASE
- [ ] Functional Design - EXECUTE（軽量。ユニット: `resource-list-keyword-search`）
  - **Rationale**: 要件書が「設計ステージで決める」とした項目が残っている。(1) `Specification` の置き場所（NFR-03 の依存方向）、(2) キーワード正規化とエスケープを Service のどこに置き、`ResourceServiceTest` でどう検証するか、(3) `keyword` の有無で Repository の経路をどう分けるか（既存の派生クエリ 6 本は残す）、(4) 空きフィルタ経路への組み込み。これらを決めずにコードを生成すると、テスト設計とずれやすい
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい性能・セキュリティ・拡張性の要件がない。拡張機能はすべて無効。検索は既存のページネーションの範囲で、全文検索インデックスはスコープ外（NFR-04）
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラ・デプロイ構成の変更なし
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装に必要。計画（Part 1）の最初のステップで、実装より先に `/update-spec` で `api-spec.md` と `screen-spec.md` を更新する（Spec-first。`requirements.md` は更新しない）。続けて BE、BE のテスト、FE、FE のテストの順に進める
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: BE・FE のテストと lint・format・Checkstyle、`/resources` の手動確認、PostgreSQL での手動確認の手順を作る。仕様書を変更するためドキュメントサイトのビルド確認が要るが、ローカルでは実行できないので PR の CI（Docs Check (docs-next)）で代替する（制約 2）

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI の品質ゲート（`CI Frontend` / `CI Backend`）が相当する

## 承認時に追加された制約

計画の承認時にユーザーから 2 点の制約が示された。以降のステージで守る。

1. **テストデータの名前**: `ResourceControllerTest` の既存テスト `create_adminWithValidRequest_returns201WithResourceResponse` は、「新会議室」（説明「新しい会議室」）を作成して削除しない。`BaseControllerTest` が `@Transactional` ではなく、H2 の実 DB に残るためである。キーワード検索のテストデータは、この「新会議室」と、既存テストの他のデータと名前も説明も重ならないものにする。既存テストの修正はスコープ外とする
2. **仕様書のビルド確認**: ローカルでは docs コンテナが起動時の `npm ci` で失敗し、`bash scripts/build-docs.sh` を実行できない。Build and Test では、PR の CI（Docs Check (docs-next)）で代替する

## Package Change Sequence (Brownfield Only)

1. `docs-next/docs/spec/`（`api-spec.md`、`screen-spec.md`）- Spec-first のため最初
2. backend - API の受け口と検索ロジック、およびテスト。FE が呼ぶ契約を先に確定する
3. frontend - フォーム、URL の受け渡し、Server Action、およびテスト
4. 変更をまたぐ確認 - 開発用ログインで `/resources` を手動確認

## Estimated Timeline
- **Total Phases**: 3（Operations はプレースホルダー）
- **Stages to Execute**: 3（Functional Design、Code Generation、Build and Test）
- **Estimated Duration**: 2〜3 時間（シートの推定工数どおり）

## Success Criteria
- **Primary Goal**: `/resources` でキーワードを入力して、名称・説明に一致するリソースだけを絞り込める
- **Key Deliverables**:
  - 更新した `api-spec.md` と `screen-spec.md`
  - BE の `keyword` 対応とテスト、FE の入力欄と Server Action の対応とテスト
  - Functional Design とビルド・テスト手順の成果物（`Docs/spec/aidlc-docs/`）
- **Quality Gates**:
  - シートの受入条件 6 項目をすべて満たす
  - 要件 FR-01〜10、NFR-01〜07 を満たす
  - `./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check` が pass する
  - 仕様書のビルド確認は、PR の CI（Docs Check (docs-next)）が pass することで代替する（制約 2）
- **Integration Testing**: `ResourceControllerTest`（H2 の実 DB）で BE を結合して検証し、FE との結合は開発用ログインでの手動確認とする
- **Operational Readiness**: 変更なし（監視・ログ・アラートに関わる新しい構成要素がない）
