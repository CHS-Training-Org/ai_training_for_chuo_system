# Frontend Components: resource-keyword-search

## Component Hierarchy

```
ResourcesPage（Server Component: resources/page.tsx）
  +-- ResourceFilterForm（Client Component）
  |     +-- キーワード入力欄（新規）
  |     +-- カテゴリ選択
  |     +-- 開始日時・終了日時
  |     +-- 「絞り込む」「リセット」ボタン
  +-- 絞り込み中メッセージ（期間指定時、既存）
  +-- リソースカード一覧 / 0 件メッセージ
  +-- PaginationNav（query に searchParams 全体を渡す。既存）
```

## ResourcesPage（`resources/page.tsx`）

- **searchParams**: `category`、`keyword`（新規）、`from`、`to`、`page`
- **処理**
  - `listResourcesAction({ category, keyword, from, to, page })` を呼ぶ。
  - `ResourceFilterForm` に `defaultKeyword={searchParams.keyword}` を渡す。
  - 0 件メッセージの出し分け（BR-12）: `keyword` が空でない、または期間（`from` と `to`）が指定されているとき「条件に一致するリソースがありません。」、どちらもなければ「リソースがありません。」
- **判定の注意**: 「`keyword` が指定されている」は、空文字でないこと。空白のみの `keyword` も指定ありとして扱う（BR-01）。

## ResourceFilterForm（`resources/ResourceFilterForm.tsx`）

### Props
| 名前 | 型 | 説明 |
|---|---|---|
| `defaultCategory` | string（任意） | カテゴリの初期値 |
| `defaultKeyword` | string（任意、新規） | キーワードの初期値 |
| `defaultFrom` | string（任意） | 開始日時の初期値 |
| `defaultTo` | string（任意） | 終了日時の初期値 |

### State
- 状態管理ライブラリは使わない。入力欄は非制御（`defaultValue`）で、送信時に `FormData` から値を取る（既存と同じ）。

### レイアウト（Q3: A）
- キーワード入力欄を、フォームの先頭に 1 行分の幅で置く（既存の 3 項目グリッドの上、`sm:col-span-3`）。
- ラベル「キーワード」、プレースホルダー「リソース名・説明で検索」、`name="keyword"`、入力種別は `search`。

### 送信処理（`handleSubmit`）
1. `FormData` から `keyword` を取得する。**trim しない**（BR-11）。
2. `keyword` が空文字でなければ `params.set("keyword", keyword)`。空文字のときは付けない（条件解除）。
3. 既存のカテゴリ、開始日時、終了日時の処理は変えない。
4. `router.push("/resources?...")` する。新しい `URLSearchParams` から作るため、`page` は常に 1 ページ目に戻る。

### リセット
- 既存どおり `router.push("/resources")`。キーワードを含むすべての条件が消える。

## Form Validation Rules
- キーワードに入力検証はない（長さ制限なし、形式制限なし）。

## API Integration Points
| 部品 | 呼び先 |
|---|---|
| `listResourcesAction`（`server/actions/resources.ts`） | `GET /api/resources`。`keyword` が空でないときだけ、クエリパラメータに含める |

## User Interaction Flows

1. 利用者がキーワードを入力して「絞り込む」を押す。
2. URL が `/resources?keyword=...`（他の条件があれば併記）になり、一覧が更新される。入力欄にはキーワードが残る。
3. ページ送りの URL にも `keyword` が引き継がれる。
4. 利用者が欄を空にして「絞り込む」を押すと、URL から `keyword` が消えて、条件が解除される。
5. 0 件のときは、「条件に一致するリソースがありません。」と表示される。
