# Frontend Components: resource-list-keyword-search

## コンポーネント階層

```
ResourcesPage (page.tsx, Server Component)
  +-- ResourceFilterForm (Client Component)    ... 変更: キーワード入力欄を追加
  +-- リソースカードのリスト                    ... 変更なし
  +-- PaginationNav                            ... 変更なし（query に keyword が含まれる）
```

## `ResourceFilterForm`

| 項目 | 内容 |
|---|---|
| Props | `defaultCategory?`、`defaultFrom?`、`defaultTo?`、`defaultKeyword?: string`（新規） |
| State | なし。入力欄は `defaultValue` を使う制御されていない入力で、送信時に `FormData` から読む（既存の方式） |
| 追加する入力欄 | ラベル「キーワード」、`id="keyword"`、`name="keyword"`、`type="text"`、`defaultValue={defaultKeyword}`、プレースホルダー「名称・説明で検索」。`maxLength` は付けない（FR-08） |
| 配置 | フォームのグリッドの最上段に、全幅（`sm:col-span-3`）の行として置く。既存の 3 欄（カテゴリ、開始日時、終了日時）の並びは変えない |
| 見出し | 「フィルタ・空き確認」のまま |

### ユーザーの操作の流れ

1. ユーザーがキーワードを入力して「絞り込む」を押す
2. `handleSubmit` が `FormData` から `keyword` を読み、`trim()` する
3. 空でなければ `params.set("keyword", ...)` する。空なら付けない（FR-05、条件の解除）
4. 既存と同じく `category`、`from`、`to` を付け、`router.push("/resources?...")` する。`page` は付けない（FR-10、最初のページに戻る）
5. 「リセット」は既存どおり `/resources` へ遷移する。入力欄の表示の同期には手を加えない（確認質問 Q2 への回答）。実装後の手動確認で、キーワード欄が消えることを再確認する

### 入力の検証

- クライアント側で検証しない。`trim()` は URL を簡潔にするための補助で、正規化の正は BE（NFR-07）
- 全角スペースのみの入力は、`trim()` で空になり URL に付かない。URL を手で書き換えて `keyword=%E3%80%80` を渡した場合も、BE が未指定として扱う

## `ResourcesPage`（`page.tsx`）

- `SearchParams` に `keyword?: string` を足す
- `listResourcesAction` の呼び出しに `keyword: params.keyword` を足す
- `ResourceFilterForm` に `defaultKeyword={params.keyword}` を渡す
- `hasTimeFilter` の表示、0 件のメッセージ、`PaginationNav` の呼び出しは変えない

## Server Action `listResourcesAction`（`resources.ts`）

- `ListResourcesParams` に `keyword?: string` を足す
- `if (params?.keyword) queryParams.keyword = params.keyword;` を、`category` の次に足す（空文字と未指定では載らない）。加工はしない

## API との接点

| 呼び出し元 | エンドポイント | 変更 |
|---|---|---|
| `listResourcesAction` | `GET /api/resources`（`/api/backend/resources` 経由。MSW のハンドラはこの形を使う） | クエリに `keyword` を追加 |

## FE のテスト（`resources.test.ts`）

- `keyword` を渡すと、API へのリクエストのクエリに `keyword` が載る
- `keyword` を渡さない、または空文字のとき、クエリに `keyword` が載らない
- 既存のテストは変更しない
