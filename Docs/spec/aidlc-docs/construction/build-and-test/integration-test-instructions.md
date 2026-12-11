# Integration Test Instructions

## Purpose
`/resources` 画面 → Server Action → `GET /api/resources` → DB の結合を確認する。API と DB の結合は `ResourceControllerTest`（H2）で自動化済み。画面を含む部分は手動で確認する（`ResourceFilterForm` の自動テストは本課題では追加していない）。

## Setup
```bash
cp frontend/.env.local.example frontend/.env.local   # 初回のみ
docker compose -f .devcontainer/docker-compose.yml up -d
cd backend && ./gradlew bootRun        # http://localhost:8080
cd frontend && pnpm dev                # http://localhost:3000
```
ブラウザのサインインはローカルでは動かない。サインイン画面の「開発専用ロール別ログインボタン」を使う。

## 手動確認シナリオ（受入条件）
ADMIN と MEMBER の両方で `/resources` を開いて確認する。

| # | 操作 | 期待結果 |
|---|---|---|
| 1 | キーワードに名称の一部（例：`会議`）を入れて「絞り込む」 | 名称または説明に含むリソースだけが表示される。URL に `keyword=会議` が付く |
| 2 | 説明文にだけある語を入れる | 該当リソースが表示される |
| 3 | 大文字・小文字を変えて入力（例：`projector` / `PROJECTOR`） | 同じ結果になる |
| 4 | キーワードを空にして「絞り込む」 | 条件が解除され全件が表示される。URL から `keyword` が消える |
| 5 | 全角スペースだけを入れて「絞り込む」 | 空と同じ扱い（全件）。URL に `keyword` が付かない |
| 6 | キーワード＋カテゴリを指定 | AND 条件で絞り込まれる |
| 7 | キーワード＋開始・終了日時を指定 | 空きのあるリソースのうち、キーワードに一致するものだけが表示される |
| 8 | 絞り込み後にブラウザをリロード | キーワード欄に入力値が残る（FR-03a） |
| 9 | 絞り込み後にページネーションで移動 | `keyword` が維持される |
| 10 | `%` を含む語を入れる | `%` を含む名称・説明だけが一致する（ワイルドカードにならない） |
| 11 | ADMIN でキーワード検索し、inactive リソースに一致させる | ADMIN には無効リソースがグレーアウトで出る。MEMBER には出ない |
| 12 | 「リセット」を押す | キーワードを含め条件がすべて消える |

## 後片付け
```bash
docker compose -f .devcontainer/docker-compose.yml down
```
