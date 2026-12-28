# Code Generation Summary: resource-keyword-search

## 変更したファイル

| 区分 | ファイル | 内容 |
|------|---------|------|
| 新規 | `backend/.../application/ResourceSearchKeyword.java` | 正規化、長さの検証、LIKE パターンの作成 |
| 新規 | `backend/.../domain/ResourceSpecifications.java` | カテゴリ、有効フラグ、キーワードの検索条件 |
| 変更 | `ResourceRepository.java`、`ResourceService.java`、`ResourceController.java` | `keyword` の受け付けと検索の経路 |
| 変更 | `backend/build.gradle.kts`、`backend/.gitignore` | jqwik 1.9.3、シードの出力、`.jqwik-database` の除外 |
| 新規 | `ResourceSearchKeywordTest.java`、`ResourceSearchKeywordPropertyTest.java`、`support/SearchKeywordArbitraries.java` | 具体例と PBT |
| 変更 | `ResourceServiceTest.java`、`ResourceControllerTest.java` | 経路の選択と H2 上の結合テスト |
| 変更 | `ResourceFilterForm.tsx`、`resources/page.tsx`、`server/actions/resources.ts`、`resources.test.ts` | 入力欄、0 件のメッセージ、クエリ |

## テスト結果

| 対象 | 変更前 | 変更後 |
|------|--------|--------|
| バックエンド `test` | 123 件成功 | 150 件成功 |
| フロントエンド `test` | 80 件成功 | 83 件成功 |

`spotlessCheck`、`checkstyleMain`（既存ファイルの警告 2 件のみ）、`pnpm lint`、`pnpm format:check`、`pnpm build` も成功した。

## 画面の確認（Chromium、開発用ログインの MEMBER、PostgreSQL）

- 確認できた：絞り込み、大文字小文字を区別しない一致、前後の空白の除去、空にして解除、カテゴリとの組み合わせ、初期値、リセット、戻る操作、キーワードがある場合の 0 件メッセージ 2 種、`%`・`_`・`\` の検索でエラーにならないこと
- 追加で確認
  - 範囲外のページ（`page=99`）で、キーワードがない場合の 0 件メッセージ 2 種
  - `keyword=%00` が 400（`VALIDATION_ERROR`）になること（PostgreSQL につないだ API）
  - ページ移動での `keyword` の保持（`pagination-nav.test.ts` の単体テスト）
- 未確認：実データで複数ページに分かれた状態のページ移動、ADMIN の画面（API の結合テストでは確認した）

## 既知の点

- 入力して送信せずに「リセット」を押すと、URL が変わらない場合は入力欄の文字が残る。
- URL を直接指定して API が 400 を返す場合（`%00`、101 文字以上）、`/resources` の画面はエラー画面になる（`%00` は修正前の 500 の画面で確認。修正後の画面は未確認）。フロントエンドには 400 の表示を追加していない（設計どおり）。

## 計画との差分

- `keyword` に NUL 文字があると PostgreSQL で 500 になることが画面の確認で分かり、ユーザーの判断で 400 にした。`api-spec.md` と業務ルール（BR-13）に条件を追加した。
- 画面の確認で、リセットやブラウザの戻る操作の後も入力欄に古い値が残ることが分かった。`page.tsx` で `ResourceFilterForm` に URL の条件を `key` として渡し、作り直すようにした。カテゴリと日時の欄にも効く。
- 画面の確認のため、dev コンテナに Playwright の Chromium と依存パッケージを入れた。リポジトリの変更はない。
- PBT のオラクル（テストコード）が絵文字を分割していた不具合を直した。本番コードの不具合ではない。

## PBT Compliance

| ルール | 状態 |
|--------|------|
| PBT-01（助言） | 適合（Functional Design に性質の一覧） |
| PBT-04（助言） | 適合（正規化の冪等性） |
| PBT-05（助言） | 適合（LIKE 照合のオラクル） |
| PBT-06（助言） | N/A（状態を持つ部品がない） |
| PBT-10（助言） | 適合（PBT と具体例をクラスで分けた） |
| PBT-02 | 適合（`escapeLike` の往復） |
| PBT-03 | 適合（エスケープと正規化の不変条件） |
| PBT-07 | 適合（`SearchKeywordArbitraries` に集約） |
| PBT-08 | 適合（縮小は有効。シードをコンソールに出力） |
| PBT-09 | 適合（jqwik 1.9.3） |
