# Integration Test Instructions

BE の結合は `ResourceControllerTest`（`@SpringBootTest` と H2）で自動化済み。FE から BE までの通しの確認は、次の手動シナリオで行う。

## Setup
```bash
docker compose -f .devcontainer/docker-compose.yml up -d
cd backend && ./gradlew bootRun
cd frontend && pnpm dev
```
サインインは「開発専用ロール別ログインボタン」を使う（ローカルではブラウザのサインインが動かない）。

## Scenarios（`http://localhost:3000/resources`）

| # | 操作 | 期待結果 |
|---|------|----------|
| 1 | キーワード欄に会議室名の一部を入れて「絞り込む」 | 名称または説明に含むリソースだけが出る。URL に `keyword=` が付く |
| 2 | 大文字・小文字を変えて検索 | 同じ結果になる |
| 3 | 前後に空白を入れて検索 | 同じ結果になる（URL の `keyword` は trim 済み） |
| 4 | 欄を空にして「絞り込む」 | `keyword` が URL から消え、全件に戻る |
| 5 | キーワードとカテゴリを同時に指定 | 両方を満たすものだけが出る |
| 6 | キーワードと開始・終了日時を同時に指定 | 空きのあるリソースのうち、キーワードに一致するものだけが出る |
| 7 | 一致なしのキーワード | 「リソースがありません。」が出る |
| 8 | 20 件超のデータで 2 ページ目へ移動 | URL の `keyword` が保持される |
| 9 | 「リセット」 | `/resources` に戻り、入力欄も空になる |
| 10 | MEMBER と ADMIN で、無効リソースの名前を検索 | MEMBER には出ず、ADMIN にはグレーアウトで出る |

## Cleanup
```bash
docker compose -f .devcontainer/docker-compose.yml down
```
