# Execution Plan

## Detailed Analysis Summary

### Transformation Scope (Brownfield Only)
- **Transformation Type**: Multiple components（DB スキーマ、backend、frontend、spec にまたがる縦切り 1 本）
- **Primary Changes**: `reservations` への繰り返し設定のカラム追加（Flyway `V002`）、`POST /api/reservations` の繰り返しパラメータと一括作成（全件ロールバック）、応答の形の変更（繰り返しのときだけ配列）、予約申請フォームの繰り返し入力欄
- **Related Components**: backend（`Reservation`、`ReservationRepository`、`ReservationService`、`ReservationController`、DTO）、frontend（`ReservationForm`、入力スキーマ、`createReservationAction`、応答のスキーマ）、DB マイグレーション、spec（`er-diagram.md`、`api-spec.md`、`screen-spec.md`）

### Change Impact Assessment
- **User-facing changes**: Yes。予約申請フォームに、繰り返しの選択と終了日の入力が加わる
- **Structural changes**: 軽微。日付を生成する処理を、他の処理から切り離した新しい部品として追加する。4 レイヤーの構成は変えない
- **Data model changes**: Yes。`reservations` に 2 カラムを追加する（`V002`）
- **API changes**: Yes。`POST /api/reservations` に任意のパラメータを追加し、繰り返しのときの応答を配列にする
- **NFR impact**: Yes。一括作成の原子性（全件ロールバック）、同一リソースへの並行申請の排他、`V002` を H2 のテストで検証できないこと

### Component Relationships (Brownfield Only)

```mermaid
flowchart LR
    SPEC["spec: er-diagram api-spec screen-spec"]
    DB["DB: Flyway V002"]
    BE["backend: Entity Service Controller DTO"]
    FE["frontend: Form Schema Action"]
    SPEC --> DB
    DB --> BE
    BE --> FE
```

- **Primary Component**: backend の `ReservationService.create`
- **Dependent Components**: frontend（`POST /api/reservations` を呼ぶ。応答の形の変更に追随する）
- **Change Type と Priority**
  - spec: Minor、Critical（Spec-first のため最初）
  - DB: Major、Critical（スキーマの変更。エンティティの名前・型・NULL 可否と一致させる）
  - backend: Major、Critical
  - frontend: Major、Important（backend の API に依存）

### Risk Assessment
- **Risk Level**: Medium
- **Rollback Complexity**: Moderate（`V002` は、適用後に戻すには、別のマイグレーションが必要。コードの変更は、通常の差し戻しで戻せる）
- **Testing Complexity**: Moderate から Complex（H2 のテストでは Flyway が実行されないため、`V002` は PostgreSQL で別途確認する。一括作成のロールバックと、並行申請の排他の検証が必要）

## Module Update Strategy

- **Update Approach**: Sequential（spec、DB と backend、frontend の順）
- **Critical Path**: spec が先、次に `V002` と Entity、`ReservationService`。frontend は、backend の API の仕様（特に応答の形）に依存する
- **Coordination Points**: `POST /api/reservations` のリクエストとレスポンス（`api-spec.md` が真実の源）、`V002` とエンティティのカラム定義
- **Testing Checkpoints**: backend 完了時に backend のテストと PostgreSQL での `V002` の確認、frontend 完了時に frontend のテスト、最後に Build and Test で全体を検証する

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
        AD["Application Design<br/><b>EXECUTE</b>"]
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
    WP --> AD
    AD --> FD
    FD --> CG
    CG --> BT
    BT --> End(["Complete"])

    style WD fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RE fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style RA fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style WP fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style CG fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style BT fill:#4CAF50,stroke:#1B5E20,stroke-width:3px,color:#fff
    style AD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style FD fill:#FFA726,stroke:#E65100,stroke-width:3px,stroke-dasharray: 5 5,color:#000
    style US fill:#BDBDBD,stroke:#424242,stroke-width:2px,stroke-dasharray: 5 5,color:#000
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
              -> Workflow Planning (進行中) -> Application Design (実行)
              [User Stories / Units Generation は SKIP]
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
  - **Rationale**: 利用者の役割は既存のまま（ペルソナの追加なし）。要件定義書に受入条件が揃っている Enhancement
- [x] Workflow Planning (IN PROGRESS)
- [ ] Application Design - EXECUTE
  - **Rationale**: 新しい部品が加わる（繰り返しの日付を生成する処理。他の処理から切り離して、単体で検証できる形にする要件 NFR-06）。応答の形が単一と配列に分かれ、frontend と backend の両方の契約が変わる。部品の責務、メソッド、依存関係を、実装の前に定義する
- [ ] Units Generation - SKIP
  - **Rationale**: 作業単位は 1 つ（繰り返し予約の縦切り）で、分割が不要

### CONSTRUCTION PHASE
- [ ] Functional Design - EXECUTE
  - **Rationale**: 業務ロジックの設計判断が複数ある。(1) 日付の生成規則（毎週、毎月の月末寄せ、終了日を含める、20 件の上限）、(2) `checkConflict` の呼び出し順序（全件チェックしてから保存するか、1 件ずつか。生成した予約どうしの重複を含む）、(3) 繰り返し設定の持ち方（各予約に同じ設定を持たせる。`series_id` や別テーブルを導入するか）、(4) 応答の形（単一と配列）、(5) フォームの入力と検証
- [ ] NFR Requirements - SKIP
  - **Rationale**: 非機能要件は、要件定義書の NFR-01〜08 で足りる。新しい性能・セキュリティ要件はない（拡張ルールも適用しない）
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更なし（DB の変更は、Flyway のマイグレーションで、Code Generation に含める）
- [ ] Code Generation - EXECUTE (ALWAYS)
  - **Rationale**: 実装が必要。着手前に、`/update-spec` で、`er-diagram.md`、`api-spec.md`、`screen-spec.md` を更新する（Spec-first）
- [ ] Build and Test - EXECUTE (ALWAYS)
  - **Rationale**: ビルド、テスト、検証が必要。`V002` を PostgreSQL で実際に実行して確認する

### OPERATIONS PHASE
- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI の品質ゲート（`CI Frontend`、`CI Backend`）で代替する

## Package Change Sequence (Brownfield Only)
1. spec（`er-diagram.md`、`api-spec.md`、`screen-spec.md`）: 仕様が真実の源のため、最初に更新する
2. DB（`V002`）と backend: エンティティと一括作成のロジック、API を提供する
3. frontend: backend の API（応答の形を含む）を呼ぶ画面を作る

## Estimated Timeline
- **Total Phases**: 3（INCEPTION、CONSTRUCTION、OPERATIONS（プレースホルダー））
- **Stages to Execute**: 残り 4（Application Design、Functional Design、Code Generation、Build and Test）
- **Estimated Duration**: 課題シートの推定工数は 1〜2 日、Issue は 1 週間以上と記載があり、食い違っている。設計の判断が複数あり、承認の関門も多いため、シートの見積りより長くなる可能性がある

## Success Criteria
- **Primary Goal**: 予約申請フォームから、毎週・毎月の繰り返し予約を、1 回の操作で一括登録できる（重複があれば全件ロールバック）
- **Key Deliverables**: 更新した仕様（3 ファイル）、`V002` のマイグレーション、backend と frontend の実装、単体テストと結合テスト
- **Quality Gates**: `./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check`、`V002` の PostgreSQL での実行確認、課題シートの受入条件の充足
