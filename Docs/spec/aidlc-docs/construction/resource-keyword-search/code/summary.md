# Code Summary：resource-keyword-search

## 仕様

- `api-spec.md`：`GET /api/resources` の `keyword`
- `screen-spec.md`：`/resources` のキーワード入力欄
- `requirements.md`：`RES-09`

## Backend

- `ResourceRepository`：`searchByKeyword`（ページあり、全件）
- `ResourceService`：`list` に `keyword` を追加。パターンの組み立ては `toLikePattern`
- `ResourceController`：`keyword` クエリパラメータ
- テスト：`ResourceServiceTest` に 3 件追加（既存の呼び出しは引数に `null` を追加）、`ResourceControllerTest` に 7 件追加

## Frontend

- `listResourcesAction`、`ResourceFilterForm`、`resources/page.tsx` に `keyword` を追加
- フォームの列数を 3 列から 4 列（中間幅は 2 列）に変更
- テスト：`resources.test.ts` に 1 件追加

## Build and Test で加えた修正

- 「リセット」で、未送信のキーワード入力が残る問題を修正（`ResourceFilterForm` の `handleReset`）

## 未実施

テストと確認の結果は `construction/build-and-test/build-and-test-summary.md` を参照。
