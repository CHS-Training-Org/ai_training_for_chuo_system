# Frontend Components: resource-keyword-search

## コンポーネントの構成

```mermaid
flowchart TD
  PAGE["resources/page.tsx Server Component"] --> FORM["ResourceFilterForm Client Component"]
  PAGE --> LIST["リソースカード一覧と 0 件メッセージ"]
  PAGE --> NAV["PaginationNav 変更なし"]
  PAGE --> ACT["listResourcesAction"]
```

## `ResourceFilterForm.tsx`（クライアントコンポーネント）

- **props**: `defaultKeyword?: string` を追加する（既存は `defaultCategory`、`defaultFrom`、`defaultTo`）。
- **状態**: 追加しない。入力は非制御（`FormData` で読む）の既存方式に合わせる。
- **追加する入力欄**
  - ラベルは「キーワード」。`name="keyword"`、`id="keyword"`。
  - `maxLength={100}`（FR-02）。プレースホルダーは「名称・説明で検索」。
  - 配置：フォームの 1 行目に全幅（`sm:col-span-3`）。その下の行に、既存のカテゴリ、開始日時、終了日時を並べる。既存のグリッド（`sm:grid-cols-3`）は変えない。
  - Enter キーでの送信は、`form` の標準の動作に任せる。
- **送信時の処理**（FR-01）: `keyword` を `trim()` し、空でなければ `params.set("keyword", ...)`。空なら付けない。
- **リセット**: `/resources` へ遷移（既存のまま、FR-03）。
- **見出し**: 「フィルタ・空き確認」を、キーワードが加わるため「フィルタ・検索」に変えるかは未決。変更しない前提で進める（要件にないため）。

## `page.tsx`（サーバーコンポーネント）

- `SearchParams` に `keyword?: string` を追加する。
- `listResourcesAction` に `keyword: params.keyword` を渡す。
- `ResourceFilterForm` に `defaultKeyword={params.keyword}` を渡す（FR-04）。
- 0 件のメッセージを、条件に応じて出し分ける（`business-rules.md` の FR-05）。`hasKeyword` は、前後の空白を除いた `params.keyword` が空でないこと。
- `PaginationNav` は変更しない。`query={params}` の `keyword` が、ページ移動で引き継がれる（`buildHref` を読んで確認済み）。

## `server/actions/resources.ts`

- `ListResourcesParams` に `keyword?: string` を追加する。
- `if (params?.keyword) queryParams.keyword = params.keyword;` を、`category`・`from`・`to` と同じ形で追加する。
- 他の呼び出し元（`admin/resources/page.tsx`、`reservations/new/page.tsx`）は `keyword` を渡さないので、影響しない。

## フォームの検証

- 入力欄の `maxLength=100` のみ。ブラウザが 101 文字目の入力を止める。
- 貼り付けなどで 101 文字以上になった場合に備えて、バックエンドの 400 が最終の防御になる。フロントエンドは、400 のエラー表示を追加しない（`maxLength` で通常は到達しないため）。

## API との接点

| 部品 | エンドポイント | 追加の情報 |
|------|----------------|-----------|
| `listResourcesAction` | `GET /api/resources` | クエリ `keyword`（任意） |

## ユーザーの操作の流れ

1. キーワードを入力して「絞り込む」を押す。
2. URL が `/resources?keyword=...`（他の条件があれば併記）になり、サーバーコンポーネントが再取得する。
3. 結果が 0 件なら、条件に応じたメッセージが出る。
4. ページ移動では `keyword` が保持される。
5. キーワードを空にして「絞り込む」を押すと、`keyword` が URL から外れて条件が解除される。
6. 「リセット」を押すと、すべての条件が消える。

## テスト

- `resources.test.ts`（Vitest と MSW）：`listResourcesAction({ keyword: "..." })` が、`keyword` をクエリに載せることを確認する。`keyword` なしでは載らないことも確認する。
- コンポーネントのテスト：現状、`ResourceFilterForm` のテストは見当たらない（確認した範囲）。追加するかは Code Generation の計画で決める。
