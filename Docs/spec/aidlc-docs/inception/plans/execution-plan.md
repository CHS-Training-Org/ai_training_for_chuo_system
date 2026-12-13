# Execution Plan — リソース一覧のキーワード検索

## Detailed Analysis Summary

### Transformation Scope

- **Transformation Type**: Single component（既存の UC-02 の縦切り拡張）
- **Primary Changes**: `GET /api/resources` に `keyword` を追加し、一覧の取得を Specification に寄せる。画面に入力欄を追加する
- **Related Components**: backend の presentation / application / domain、frontend の `/resources` と BFF、仕様書 3 ファイル

### Change Impact Assessment

- **User-facing changes**: Yes - `/resources` にキーワード入力欄と、0 件のときの文言を追加
- **Structural changes**: Yes（小） - `ResourceRepository` に `JpaSpecificationExecutor` を追加し、domain に `ResourceSpecifications` を新設。派生クエリ 6 本を置き換える
- **Data model changes**: No
- **API changes**: Yes（後方互換） - 任意パラメータの追加のみ
- **NFR impact**: No

### Component Relationships

- **Primary Component**: backend `ResourceService` / `ResourceRepository`
- **Dependent Components**: frontend `listResourcesAction` → `page.tsx` → `ResourceFilterForm`
- **Shared Components**: なし（FE の型 `ResourceResponseSchema` は変わらない）

| コンポーネント | Change Type | Priority |
|---|---|---|
| 仕様書（api-spec / screen-spec / requirements） | Minor | Critical（実装より先） |
| `ResourceSpecifications`（新規）・`ResourceRepository` | Minor | Critical |
| `ResourceService`・`ResourceController` | Minor | Critical |
| `listResourcesAction`・`page.tsx`・`ResourceFilterForm.tsx` | Minor | Important |
| テスト（BE 2 クラス・FE 1 ファイル） | Minor | Critical |

### Risk Assessment

- **Risk Level**: Low
- **Rollback Complexity**: Easy（スキーマ変更なし、任意パラメータの追加のみ）
- **Testing Complexity**: Simple
- **既知のリスク**:
  - H2 で TEXT（CLOB）列に `lower` と `like` をかけたときの動作は、テストで実際に確かめるまで確定しない。動かない場合は、`description` を `cb.lower(cb.coalesce(...))` などで文字列として扱う方法に切り替える
  - 派生クエリを置き換えるため、`ResourceServiceTest` の既存の `list_*` のスタブを書き換える。振る舞いの検証内容は変えない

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
    linkStyle default stroke:#333,stroke-width:2px
```

### Text Alternative

```text
INCEPTION:    Workspace Detection (COMPLETED) -> Reverse Engineering (COMPLETED)
              -> Requirements Analysis (COMPLETED) -> User Stories (SKIP)
              -> Workflow Planning (COMPLETED) -> Application Design (SKIP)
              -> Units Generation (SKIP)
CONSTRUCTION: Functional Design / NFR Requirements / NFR Design /
              Infrastructure Design (SKIP) -> Code Generation (COMPLETED)
              -> Build and Test (COMPLETED)
OPERATIONS:   Operations (PLACEHOLDER: CI Frontend / CI Backend)
```

## Phases to Execute

### INCEPTION PHASE

- [x] Workspace Detection (COMPLETED)
- [x] Reverse Engineering (COMPLETED)
- [x] Requirements Analysis (COMPLETED)
- [x] User Stories (SKIPPED)
  - **Rationale**: 利用者の種類は 1 つ（全ロール共通の一覧）。受入条件は課題シートと requirements.md に揃っている
- [x] Execution Plan (COMPLETED)
- [ ] Application Design - SKIP
  - **Rationale**: 既存の層の境界の中の変更。新しく作るのは domain の `ResourceSpecifications` 1 クラスで、設計は下の「実装方針」で足りる
- [ ] Units Generation - SKIP
  - **Rationale**: FE と BE を 1 つの縦切り Unit（Issue #23）として実装する

### CONSTRUCTION PHASE

- [ ] Functional Design - SKIP
  - **Rationale**: 業務ルール（FR-05〜FR-07 の正規化・エスケープ・NULL）は requirements.md で確定済み。データモデルの追加もない
- [ ] NFR Requirements - SKIP
  - **Rationale**: 新しい性能・セキュリティ要件はない（Extension もすべて無効）
- [ ] NFR Design - SKIP
  - **Rationale**: NFR Requirements を実行しないため
- [ ] Infrastructure Design - SKIP
  - **Rationale**: インフラの変更はない
- [x] Code Generation - EXECUTE (ALWAYS) (COMPLETED)
  - **Rationale**: 実装とテストの作成。Part 1 で手順のチェックリストを提示し、承認後に Part 2 で実装する
- [x] Build and Test - EXECUTE (ALWAYS) (COMPLETED)
  - **Rationale**: lint・フォーマット・ユニットテストの実行と結果の記録

### OPERATIONS PHASE

- [ ] Operations - PLACEHOLDER
  - **Rationale**: BookFlow では CI（`CI Frontend` / `CI Backend`）を Operations 相当として扱う

## 実装方針（Code Generation の入力）

### バックエンド

- **`ResourceSpecifications`（domain、新規）**：次の 3 つの部品を static メソッドで提供する
  - `isActive()`：`is_active = true`
  - `hasCategory(ResourceCategory)`：カテゴリの一致
  - `keywordContains(String)`：`lower(name) LIKE %kw% ESCAPE '\'` OR `lower(description) LIKE %kw% ESCAPE '\'`。kw は小文字化し、`\` `%` `_` をエスケープ済みのもの
- **`ResourceRepository`**：`JpaSpecificationExecutor<Resource>` を追加する。呼び出し元が `ResourceService` とそのテストだけなので、派生クエリ 6 本（`findByIsActiveTrue` ほか）は削除する。`findByIdForUpdate` は残す
- **`ResourceService`**：
  - `list` に `String keyword` を追加する
  - 前後の空白を除き、空なら null にする（正規化のヘルパー）
  - 条件を `Specification.allOf(...)` で組み立てる。条件がないときは `Specification.unrestricted()` を使い、null は渡さない
  - DB ページングの経路は `findAll(spec, pageable)`、from/to の経路は `findAll(spec)` を使う
- **`ResourceController`**：`@RequestParam(required = false) String keyword` を追加し、そのまま Service に渡す（正規化は Service の責務）

### フロントエンド

- **`listResourcesAction`**：`ListResourcesParams` に `keyword` を追加し、値があればクエリに載せる
- **`page.tsx`**：`SearchParams` に `keyword` を追加し、Action と `defaultKeyword` に渡す。FR-13 の 0 件の文言を出す
- **`ResourceFilterForm.tsx`**：作業中の変更を活かす。keyword を trim してから付け、整形の残り（`{" "}`）を消す。項目が 4 つになるので、狭い幅で崩れないか確認する

### テスト

- **`ResourceServiceTest`（Mockito）**：
  - 既存の `list_*` 4 件のスタブを `findAll(any(Specification.class), any(Pageable.class))` などに書き換える
  - 追加：keyword ありでも from/to の経路が動くこと
  - 追加：空白だけの keyword が条件なしと同じ呼び出しになること
- **`ResourceControllerTest`（H2・検索ロジックの本体の検証）**：次を追加する
  - name の部分一致
  - description の部分一致
  - 大文字小文字を区別しないこと
  - description が NULL でも name で一致すること
  - category と keyword の AND
  - from/to と keyword の AND
  - 空白だけの keyword は全件
  - `%` が文字として扱われること
  - MEMBER には無効リソースが出ないこと
- **`resources.test.ts`（Vitest + MSW）**：`server.use` でリクエスト URL を捕まえ、keyword がクエリに載ることを確かめる

## Package Change Sequence

1. 仕様書（`/update-spec`）：`api-spec.md` → `screen-spec.md` → `requirements.md` UC-02
2. backend：domain（Specification・Repository）→ application（Service）→ presentation（Controller）→ テスト
3. frontend：Server Action → `page.tsx` → `ResourceFilterForm.tsx` → テスト
4. Build and Test：`./gradlew spotlessApply checkstyleMain test`、`pnpm lint`・`pnpm format:check`・`pnpm test`

FE は BE の任意パラメータを使うだけなので、BE を先に終えれば順番の制約はほかにない。

## Estimated Timeline

- **Total Phases**: 実行するステージは残り 2 つ（Code Generation、Build and Test）
- **Estimated Duration**: 2〜3 時間（課題シートの見積もりどおり）

## Success Criteria

- **Primary Goal**: 課題シートの受入条件 6 項目を満たす
- **Key Deliverables**: 仕様書 3 ファイルの更新、BE・FE の実装、BE・FE のテスト追加
- **Quality Gates**:
  - `./gradlew test`・`checkstyleMain`・`spotlessCheck` が通る
  - `pnpm lint`・`pnpm format:check`・`pnpm test` が通る
  - CI Backend / CI Frontend が通る
