# Integration Test Instructions

## Purpose

H2 の自動テストでは確かめられない、PostgreSQL 上の実クエリ（`lower(?)` と `like ... escape` を含む）と、ブラウザでの画面の動きを確かめる。

## 1. PostgreSQL での API 確認（読み取りのみ）

### Setup

```bash
cd backend && ./gradlew bootRun --offline     # DB_URL は postgres:5432（DevContainer の環境変数）
```

`curl -s localhost:8080/actuator/health` が 200 になるまで待つ。開発用のトークンは、`frontend/.env.local` の `COGNITO_CLIENT_ID` を使い、cognito-local へ `InitiateAuth`（`USER_PASSWORD_AUTH`、パスワードは `src/server/actions/dev-auth.ts` の開発用の値）で取得する。

### Scenarios（`GET /api/resources?keyword=...`）

| # | 入力 | 期待 |
|---|------|------|
| 1 | `keyword` なし | 全件（MEMBER は有効なもののみ） |
| 2 | `会議室` | 名称に一致するものだけ |
| 3 | `ホワイトボード` | 説明にだけ一致するリソースが返る |
| 4 | `4K` と `4k` | 同じ結果（大文字小文字を区別しない） |
| 5 | `%`、`_`、`\` | 0 件（ワイルドカードではなくリテラル） |
| 6 | 半角・全角の空白のみ | 未指定と同じ（全件） |
| 7 | ` 会議室　`（前後に空白） | `会議室` と同じ |
| 8 | `keyword` + `category` | AND 条件 |
| 9 | `keyword` + `from`/`to` | 占有除外と併用できる |
| 10 | `keyword` + `size=1&page=1` | `totalElements` は全体の件数、2 件目が返る |
| 11 | ADMIN で `会議室` | 無効なリソースも含む（MEMBER より多い） |

### Cleanup

```bash
pkill -f bootRun     # バックエンドを止める。取得したトークンのファイルは削除する
```

## 2. ブラウザでの手動確認（`/resources`）

1. FE（`http://localhost:3000`）のサインイン画面で「開発専用ロール別ログイン」を使う
2. `/resources` に「キーワード」入力欄が最上段に全幅で表示される
3. キーワードを入れて「絞り込む」を押すと、URL に `keyword=` が付き、一覧が絞られる。リロードしても入力欄に値が残る
4. 前後に空白だけを入れると、URL に `keyword` が付かない
5. カテゴリ、開始・終了日時と併用できる
6. 2 ページ目以降へ移動しても `keyword` が引き継がれる
7. 該当なしのとき「リソースがありません。」が表示される
8. 「リセット」を押した後、キーワード欄が空に戻るか確認する（STEP-03 では消えることを確認済み。再現した場合のみ別課題として記録する）
