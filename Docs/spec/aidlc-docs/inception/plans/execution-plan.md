# Execution Plan：リソース一覧のキーワード検索

## Detailed Analysis Summary

### Transformation Scope

- **Transformation Type**：既存コンポーネント内の機能追加
- **Primary Changes**：`GET /api/resources` の `keyword` と、一覧画面の入力欄
- **Related Components**：backend、frontend、仕様書

### Change Impact Assessment

- **User-facing changes**：Yes（フィルタフォームに入力欄を追加）
- **Structural changes**：No
- **Data model changes**：No（マイグレーションなし）
- **API changes**：Yes（任意パラメータの追加。後方互換）
- **NFR impact**：小（`LIKE` の部分一致はインデックスを使わない。社内のリソース件数なら許容と見込む。未計測）

### Component Relationships

`ResourceFilterForm` -> `ResourcesPage` -> `listResourcesAction` -> `ResourceController` -> `ResourceService` -> `ResourceRepository`

`listResourcesAction` は `/reservations/new` と `/admin/resources` も使うが、`keyword` は任意なので影響しない。

### Risk Assessment

- **Risk Level**：Low
- **Rollback Complexity**：Easy
- **Testing Complexity**：Moderate（2 経路、ロール、H2 と PostgreSQL の差）

## 設計方針

- `keyword` が指定されたときだけ、新しい `@Query`（JPQL）の検索メソッドを使う。未指定時は今のメソッドのまま（確認質問の回答）
- 検索メソッドはページあり（`from`/`to` なし）と全件（`from`/`to` あり）の 2 つ。カテゴリと有効フラグは条件として渡す
- `LIKE` のパターンは Java 側で組み立てる（前後の空白を除去、小文字化、`%` `_` とエスケープ文字をエスケープ）。SQL には null のキーワードを渡さない
- `ResourceService.list` に `keyword` を引数として追加する。既存テストは呼び出しに `null` を足すだけで、スタブと検証内容は変えない
- 任意のカテゴリ（null）を JPQL に渡す書き方は、PostgreSQL で型の推論に失敗する場合があるため、実 DB でも確認する

## Workflow Visualization

```mermaid
flowchart TD
    Start(["User Request"]) --> WD
    subgraph INCEPTION["INCEPTION PHASE"]
        WD["Workspace Detection<br/>COMPLETED"] --> RE["Reverse Engineering<br/>COMPLETED"]
        RE --> RA["Requirements Analysis<br/>COMPLETED"]
        RA --> US["User Stories<br/>SKIP"]
        US --> WP["Workflow Planning<br/>IN PROGRESS"]
        WP --> AD["Application Design<br/>SKIP"]
        AD --> UG["Units Generation<br/>SKIP"]
    end
    subgraph CONSTRUCTION["CONSTRUCTION PHASE"]
        FD["Functional Design<br/>SKIP"] --> NFRA["NFR Requirements<br/>SKIP"]
        NFRA --> NFRD["NFR Design<br/>SKIP"]
        NFRD --> ID["Infrastructure Design<br/>SKIP"]
        ID --> CG["Code Generation<br/>EXECUTE"]
        CG --> BT["Build and Test<br/>EXECUTE"]
    end
    UG --> FD
    BT --> OPS["Operations<br/>PLACEHOLDER"]
    OPS --> End(["Complete"])
```

テキスト代替：Workspace Detection、Reverse Engineering、Requirements Analysis は完了。Workflow Planning の後は、設計系のステージをすべて省き、Code Generation と Build and Test を実行する。

## Phases to Execute

### INCEPTION PHASE

- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIPPED) - 学習者の指示。受入条件は課題シートと要件書にある
- [ ] Application Design - SKIP：新しいコンポーネントやサービスがない
- [ ] Units Generation - SKIP：縦切りの 1 ユニットで足りる

### CONSTRUCTION PHASE

- [ ] Functional Design - SKIP：新しいデータモデルや複雑な業務ルールがない。方針は本書に記載
- [ ] NFR Requirements - SKIP：新しい非機能要件がない
- [ ] NFR Design - SKIP：NFR Requirements を省くため
- [ ] Infrastructure Design - SKIP：インフラの変更がない
- [ ] Code Generation - EXECUTE
- [ ] Build and Test - EXECUTE

### OPERATIONS PHASE

- [ ] Operations - PLACEHOLDER

## Package Change Sequence

1. 仕様書（`api-spec.md`、`screen-spec.md`、`requirements.md`）
2. backend（API とテスト）
3. frontend（Server Action、画面、テスト）

## Estimated Timeline

- **実行するステージ**：残り 2（Code Generation、Build and Test）
- **所要時間**：課題シートの推定は 2〜3 時間（学習者の作業全体）

## Success Criteria

- **Primary Goal**：名称か説明のキーワードでリソースを絞り込める
- **Key Deliverables**：仕様の更新、実装、追加テスト
- **Quality Gates**：`./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm lint`、`pnpm format:check`、`pnpm build`、`pnpm test`
- **Integration Testing**：PostgreSQL に接続して API の検索を確認し、画面で操作を確認する（環境が使えない場合は未確認と報告する）
