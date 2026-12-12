# Execution Plan: CSV 帳票出力（UC-09）

## Detailed Analysis Summary

### Transformation Scope
- **Transformation Type**: 単一機能の追加（縦切り 1 本）
- **Primary Component**: backend（新規 API）と frontend（新規画面）
- **Infrastructure**: 変更なし（DB スキーマ変更なし、Flyway 追加なし）

### Change Impact Assessment
- **User-facing changes**: あり（`/admin/reservations` の新設、ADMIN のみ）
- **Structural changes**: なし（既存 4 レイヤーに沿って新規クラスを追加）
- **Data model changes**: なし（`reservations` を読み取るのみ）
- **API changes**: あり（`GET /api/reports/reservations/csv` の追加。既存 API は変更しない）
- **NFR impact**: あり（ADMIN 限定、CSV インジェクション対策、メモリ使用量）

### Component Relationships
- **Primary Component**: backend（Reservation 系）
- **Dependent Components**: frontend（BFF と管理画面）
- **Supporting Components**: spec 3 ファイル、サイドバーの管理メニュー

| 対象 | 変更種別 | 理由 | 優先度 |
|------|---------|------|--------|
| ReservationRepository | Minor | 期間・ステータスで絞る CSV 用クエリを追加 | Critical |
| ReportService / CsvWriter（新規） | Major | CSV 生成と絞り込み | Critical |
| ReportController（新規） | Major | エンドポイントと ADMIN 認可 | Critical |
| frontend 取得経路（Route Handler） | Major | JSON 前提の api-client では CSV を扱えない | Critical |
| `/admin/reservations`（新規画面） | Major | フォームとボタン | Critical |
| 管理メニュー | Minor | 新画面へのリンク | Important |
| spec 3 ファイル | Minor | Spec-first | Critical |

### Risk Assessment
- **Risk Level**: Low（読み取り専用、既存の振る舞いに影響しない）
- **Rollback Complexity**: Easy（追加のみ）
- **Testing Complexity**: Moderate（認可、エスケープ、BOM、フロントエンドのダウンロード）

## Module Update Strategy
- **Update Approach**: Sequential（spec -> backend -> frontend）
- **Critical Path**: backend の API が先。frontend はその契約に依存
- **Testing Checkpoints**: backend 完了時に `./gradlew test`、frontend 完了時に `pnpm test` と lint

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"])
    subgraph INCEPTION["INCEPTION PHASE"]
        WD["Workspace Detection<br/>COMPLETED"]
        RE["Reverse Engineering<br/>COMPLETED"]
        RA["Requirements Analysis<br/>COMPLETED"]
        US["User Stories<br/>SKIP"]
        WP["Workflow Planning<br/>IN PROGRESS"]
        AD["Application Design<br/>EXECUTE"]
        UG["Units Generation<br/>SKIP"]
    end
    subgraph CONSTRUCTION["CONSTRUCTION PHASE"]
        FD["Functional Design<br/>EXECUTE"]
        NFRA["NFR Requirements<br/>SKIP"]
        NFRD["NFR Design<br/>SKIP"]
        ID["Infrastructure Design<br/>SKIP"]
        CG["Code Generation<br/>EXECUTE"]
        BT["Build and Test<br/>EXECUTE"]
    end
    subgraph OPERATIONS["OPERATIONS PHASE"]
        OPS["Operations<br/>PLACEHOLDER"]
    end
    Start --> WD --> RE --> RA --> WP --> AD --> FD --> CG --> BT --> OPS
    OPS --> End(["Complete"])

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
    linkStyle default stroke:#333,stroke-width:2px
```

### Text Alternative
1. Workspace Detection（完了）-> Reverse Engineering（完了）-> Requirements Analysis（完了）-> Workflow Planning
2. Application Design（実行）-> Functional Design（実行）
3. `/update-spec` で spec を更新（Code Generation の前）
4. Code Generation（実行）-> Build and Test（実行）-> Operations（CI）

## Phases to Execute

### INCEPTION
- [x] Workspace Detection（完了）
- [x] Reverse Engineering（完了）
- [x] Requirements Analysis（完了）
- [ ] User Stories - **SKIP**。利用者は ADMIN のみで、課題シートに受入条件がある
- [x] Workflow Planning（このステージ）
- [ ] Application Design - **EXECUTE**。ReportController / ReportService / CsvWriter とフロントエンド取得経路の新規コンポーネントがあり、出力方式・ライブラリ・取得方式の設計判断が残っている
- [ ] Units Generation - **SKIP**。縦切り 1 本の単一ユニット（`csv-export`）で分解不要

### CONSTRUCTION（ユニット: csv-export）
- [ ] Functional Design - **EXECUTE**。列定義、フィルタの意味、エスケープ、CSV インジェクション対策、ステータスの日本語表記のルールを確定する
- [ ] NFR Requirements - **SKIP**。NFR は requirements.md に定義済みで、Application Design と Functional Design に織り込む。拡張ルールは適用しない
- [ ] NFR Design - **SKIP**。NFR Requirements をスキップするため
- [ ] Infrastructure Design - **SKIP**。インフラの変更なし
- [ ] Code Generation - **EXECUTE**（必須）。spec 更新（`/update-spec`）を先に行う
- [ ] Build and Test - **EXECUTE**（必須）

### OPERATIONS
- [ ] Operations - プレースホルダー（CI の `CI Frontend` / `CI Backend` が品質ゲート）

## Success Criteria
- **Primary Goal**: ADMIN が予約一覧を条件付きで CSV ダウンロードできる
- **Key Deliverables**: backend API、`/admin/reservations`、spec 更新、テスト
- **Quality Gates**: `./gradlew test`・`spotlessCheck`・`checkstyleMain`、`pnpm test`・`lint`・`format:check`、受入条件 5 項目、PR の `@claude pr-review` が「完了」
