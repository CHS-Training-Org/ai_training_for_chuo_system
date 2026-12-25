# Integration Test Instructions

## API と DB（H2）
```bash
cd backend && ./gradlew test --tests "*ResourceControllerTest"
```

## 実 PostgreSQL と画面（手動）
backend と frontend を起動し、開発用ログインで `/resources` を開く。シードデータで次を確認する。

| 操作 | 期待する結果 |
|---|---|
| キーワード「会議室」で絞り込む | 第1会議室だけが表示される |
| 「4k」で絞り込む | プロジェクターA が表示される |
| 「%」で絞り込む | 「条件に一致するリソースがありません。」 |
| 欄を空にして「絞り込む」 | URL から keyword が消え、全件が表示される |
| 「会議室」＋カテゴリ「備品」 | 0 件 |
