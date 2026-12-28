# Integration Test Instructions

## H2 上の結合テスト（自動）

```bash
cd backend && ./gradlew test --tests '*ResourceControllerTest*'
```

キーワードの一致、ワイルドカード、AND 条件、ロール、ページの件数、400、SQL の束縛を確認する。

## PostgreSQL と画面の確認（手動）

`./gradlew bootRun` と `pnpm dev` を起動し、開発用ログインボタンから `/resources` を開く。

- 絞り込み、空にして解除、リセット、ブラウザの戻る
- 0 件のメッセージ
- `%`・`_`・`\` の検索がエラーにならない
- `GET /api/resources?keyword=%00` が 400
