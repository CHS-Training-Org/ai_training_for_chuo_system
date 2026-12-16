# Business Logic Model: resource-keyword-search

要件定義書（FR-01〜12）と、Functional Design の回答（Q1: Specification をキーワード指定時のみ使う、Q2: 空文字の判定は Controller、Q3: 入力欄はフォーム先頭）に基づく。

## 全体の流れ

```mermaid
sequenceDiagram
    participant U as 利用者
    participant F as ResourceFilterForm
    participant P as page.tsx
    participant A as listResourcesAction
    participant C as ResourceController
    participant S as ResourceService
    participant R as ResourceRepository
    U->>F: キーワードを入力して絞り込む
    F->>P: URL に keyword を付与 空欄なら付与しない
    P->>A: category keyword from to page
    A->>C: GET /api/resources keyword
    C->>C: 空文字を null にする
    C->>S: list category keyword from to isAdmin pageable
    S->>R: 条件に応じた取得
    R-->>S: Resource
    S-->>C: Page of ResourceResponse
    C-->>A: JSON
    A-->>P: 一覧
```

## Controller の処理

1. `keyword` が空文字（`""`）なら `null` にする。前後の空白は除去しない。
2. `from` と `to` の片方だけの指定は、従来どおり 400 `VALIDATION_ERROR`（`keyword` は検証エラーを起こさない）。
3. `ResourceService.list(category, keyword, from, to, isAdmin, pageable)` を呼ぶ。

## Service の処理（`list`）

Service には、`keyword` として `null` か、1 文字以上の文字列だけが渡る。Service では再度の空文字判定をしない。

| keyword | 期間（from/to） | 取得方法 |
|---|---|---|
| null | なし | 従来どおり（派生クエリメソッド。ロールとカテゴリの 4 分岐）。ページング付き |
| null | あり | 従来どおり（全候補を取得、占有予約を除外、手動ページング） |
| あり | なし | 検索条件（下記）で `findAll(spec, pageable)`。ページングは DB 側 |
| あり | あり | 検索条件で `findAll(spec)`（全候補）、占有予約を除外、手動ページング |

### 検索条件（keyword 指定時）

次の条件を AND で組み合わせる。

1. キーワード条件: 名称または説明に keyword を含む（大文字・小文字を区別しない）
2. ロール条件: ADMIN 以外のときだけ、有効なリソース（`is_active = true`）に限る
3. カテゴリ条件: `category` が指定されたときだけ、そのカテゴリに限る

### 空き確認との関係

期間指定（`from` / `to`）の占有判定は、既存の `overlaps`（半開区間）と、占有予約の一括取得をそのまま使う。キーワードは候補を絞る前段の条件であり、占有判定のロジックは変えない。

## 画面側の処理

1. フォームの送信時に `keyword` の入力値を取得し、空文字でなければ URL パラメータに付ける（trim しない）。
2. ページは `searchParams.keyword` を Server Action に渡し、入力欄の初期値にも渡す。
3. ページ送りの URL は、既存の仕組み（`PaginationNav` に `searchParams` 全体を渡す）で `keyword` を引き継ぐ。
