# Execution Plan - usage-statistics（利用実績の集計・グラフ表示）

- **作成日時**: 2026-12-21T07:14:54Z
- **対象 Issue**: #28
- **対象シート**: `docs-next/docs/spec/enhancements/intermediate/usage-statistics.md`
- **ブランチ**: `feature/CHS-aoki-kazuhiko/28-usage-statistics`

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Single component（既存の 4 層構成と画面パターンの中に、新しい機能を 1 本足す縦切り）
- **Primary Changes**: 統計 API `GET /api/statistics/resources`（ADMIN 限定）と、管理画面 `/admin/statistics`（recharts の棒グラフと一覧表）を新設する
- **Related Components**:
  - BE（新規）: `StatisticsController`、`StatisticsService`、統計の DTO
  - BE（変更）: `ReservationRepository`（期間と重なる APPROVED の予約を取る JPQL を追加）
  - FE（新規）: `src/app/(authenticated)/admin/statistics/`（page と Client Component）、`src/server/actions/statistics.ts`、型と Zod スキーマ
  - FE（変更）: `nav-items.ts`（ADMIN に「利用実績」）、`package.json`（`recharts` を追加）
  - 仕様書: `api-spec.md`、`screen-spec.md`、`requirements.md`、`spec/index.md`

### Change Impact Assessment
- **User-facing changes**: Yes - ADMIN に新しい画面とナビ項目が増える。MEMBER / APPROVER の画面は変わらない
- **Structural changes**: Yes（小） - 新しい Controller・Service を追加する。既存のレイヤー構成は変えない
- **Data model changes**: No - テーブル・カラムの追加なし（Flyway のマイグレーション不要）。Repository に検索メソッドを 1 本足すだけ
- **API changes**: Yes - 新規エンドポイント 1 本。既存の API は変更しない
- **NFR impact**: No - 認可は既存の `@PreAuthorize` と `AdminLayout` のパターンに乗る。性能要件の追加なし（期間の上限なしは既知のリスクとして要件に記録済み）

### Component Relationships (Brownfield Only)

```text
[AdminLayout] --> [statistics/page.tsx (Server)] --> [StatisticsClient (Client, recharts)]
                          |
                          v
              [server/actions/statistics.ts] --(Bearer)--> [StatisticsController]
                                                                  |
                                                                  v
                                                         [StatisticsService]
                                                            |            |
                                                            v            v
                                              [ResourceRepository] [ReservationRepository]
```

### Risk Assessment
- **Risk Level**: Low〜Medium
  - Low: 既存データは読むだけで、書き込みや既存 API の変更がない
  - Medium の要因: 期間の切り詰めの計算（境界の取り違え）、当月の初期値のタイムゾーン、`recharts` と React 19 の組み合わせ、jsdom での recharts のテスト（`ResponsiveContainer` が幅 0 になる）
- **Rollback Complexity**: Easy（新規ファイルが中心。既存の変更はナビ 1 行と Repository のメソッド 1 本）
- **Testing Complexity**: Moderate（集計ルールの境界のケースが多い。BE は Service の単体テストと Controller の結合テスト、FE は当月の算出の純関数と画面のテスト）

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"])

    subgraph INCEPTION["INCEPTION PHASE"]
        WD["Workspace Detection<br/><b>COMPLETED</b>"]
        RE["Reverse Engineering<br/><b>COMPLETED</b>"]
        RA["Requirements Analysis<br/><b>COMPLETED</b>"]
        US["User Stories<br/><b>COMPLETED</b>"]
        WP["Workflow Planning<br/><b>IN PROGRESS</b>"]
        AD["Application Design<br/><b>EXECUTE</b>"]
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
        OPS["Operations (CI)<br/><b>PLACEHOLDER</b>"]
    end

    Start --> WD
    WD --> RE
    RE --> RA
    RA --> US
    US --> WP
    WP --> AD
    AD --> CG
    CG --> BT
    BT --> OPS
    OPS --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style US fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style AD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style UG fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style FD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRA fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style NFRD fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style ID fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style OPS fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
    style Start fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style End fill:#CE93D8,stroke:#6A1B9A,stroke-width:3px,color:#000
    style INCEPTION fill:#BBDEFB
    style CONSTRUCTION fill:#C8E6C9
    style OPERATIONS fill:#FFF59D

    linkStyle default stroke:#333,stroke-width:2px
```

テキストでの代替表現:

```text
WD(済) -> RE(済) -> RA(済) -> US(済) -> WP(実施中) -> AD(実施) -> CG(実施) -> BT(実施) -> OPS(CI)
スキップ: Units Generation / Functional Design / NFR Requirements / NFR Design / Infrastructure Design
```

## Phases to Execute

### INCEPTION PHASE
- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (COMPLETED)
- [x] Execution Plan (IN PROGRESS)
- [ ] Application Design - EXECUTE（Minimal〜Standard の深さ）
  - **Rationale**: 新しい Controller・Service・DTO・画面・Server Action を作る（判定基準「New components or services needed」に該当）。集計を Service のどこで行うか、Repository に足すクエリの形、FE の Server / Client の分け方、当月を算出する関数の置き場所を、コードを書く前に決めておく
- [ ] Units Generation - SKIP
  - **Rationale**: BE と FE を 1 本の縦切り（Issue #28）として実装する単一ユニット。分割の必要がない

### CONSTRUCTION PHASE
- [ ] Functional Design - SKIP
  - **Rationale**: 集計ルール（半開区間、重なりの条件、切り詰め、APPROVED のみ、全リソースを含める、並び順、分単位）は、要件 FR-04・FR-05 と「AI が置いた既定の判断」、US-03 の具体例（44,640 分など）で確定している。新しいデータモデルもない。Functional Design を作っても同じ内容の写しになる
- [ ] NFR Requirements - SKIP
  - **Rationale**: 性能・可用性の新しい要件がない。認可は既存パターン（`@PreAuthorize` と `AdminLayout`）で足りる。技術選定（`recharts`）は Requirements Analysis で決定済み
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実施しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラ・デプロイ構成の変更なし。DB マイグレーションも不要
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: Part 1 で番号付きの計画を作って承認を得てから、Part 2 で実装する。最初のステップは `/update-spec` による仕様書の更新（Spec-first）
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: BE（spotless・checkstyle・test）と FE（lint・format:check・test・build）の実行と、開発専用ロール別ログインでの画面確認

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI 品質ゲート（`CI Frontend` / `CI Backend`）を Operations 相当とする

## Package Change Sequence (Brownfield Only)

縦切り 1 本の中で、次の順に進める（Code Generation の Part 1 で細かいステップに分ける）。

1. 仕様書（`/update-spec`）: `api-spec.md` に統計 API、`screen-spec.md` に `/admin/statistics`、`requirements.md` に UC-10 と権限表、`spec/index.md` の総数表記
2. BE: Repository → Service → DTO・Controller → テスト（Service の単体テスト、Controller の結合テスト）
3. FE: `recharts` の追加 → 型・Zod・Server Action → 当月の算出関数 → 画面（page と Client Component）→ ナビ → テスト

BE を先にするのは、FE が API の形（レスポンスの Zod スキーマ）に依存するため。

## Estimated Timeline
- **Total Phases**: 実施するステージは残り 3 つ（Application Design、Code Generation、Build and Test）
- **Estimated Duration**: 1〜2 日（中級課題の目安）

## Success Criteria
- **Primary Goal**: ADMIN が `/admin/statistics` で、指定期間のリソース別の承認済み予約の件数と合計時間を、棒グラフと一覧表で確認できる
- **Key Deliverables**:
  - 更新した仕様書（api-spec / screen-spec / requirements / spec/index）
  - `GET /api/statistics/resources`（ADMIN 限定、OpenAPI に反映）
  - `/admin/statistics` 画面とナビ項目
  - BE と FE のテスト
- **Quality Gates**:
  - 課題シートの受入条件 5 項目と、要件書の追加の確認項目（切り詰めの境界、ステータスの除外、0 件・無効なリソース、並び順、400・403、当月の初期値と Asia/Tokyo）がテストで確認できる
  - `./gradlew spotlessApply checkstyleMain test` と `pnpm lint`・`pnpm format:check`・`pnpm test`・`pnpm build` が通る
  - 4 層アーキテクチャを守っている（集計ロジックは application 層）
- **Integration Testing**: 開発専用ロール別ログインで、ADMIN は画面が表示され期間の変更で再描画されること、MEMBER / APPROVER は 403 画面になりナビに出ないことを確認する
- **Operational Readiness**: CI（`CI Frontend` / `CI Backend`）が通ること
