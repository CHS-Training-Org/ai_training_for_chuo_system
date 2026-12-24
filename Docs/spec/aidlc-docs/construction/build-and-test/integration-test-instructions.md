# Integration Test Instructions

PostgreSQL と cognito-local を使う手動確認。

## Setup

```bash
cd backend && ./gradlew bootRun
cd frontend && pnpm dev
```

## Scenarios

`http://localhost:3000` の開発専用ログインでサインインし、`/resources` を開く。

| 操作 | 期待結果（初期データ） |
|---|---|
| キーワード「ホワイトボード」で絞り込む | 第1会議室だけが表示される |
| 「4k」で絞り込む | プロジェクターA が表示される |
| 「%」で絞り込む | 「リソースがありません。」と表示される |
| キーワードを空にして絞り込む | 全件に戻る |
| 「会議」とカテゴリ「社用車」で絞り込む | 0 件になる |
| 「リセット」を押す | 入力欄が空になる |
| フィルタフォームの見た目を画面幅を変えて見る | 入力欄が崩れない |
