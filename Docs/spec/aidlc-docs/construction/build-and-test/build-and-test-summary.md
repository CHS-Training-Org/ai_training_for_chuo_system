# Build and Test Summary（2026-12-28）

## Build

| 対象 | 結果 |
|------|------|
| バックエンド（`./gradlew clean build -x test`） | 成功 |
| フロントエンド（`pnpm install --frozen-lockfile`、`pnpm build`） | 成功 |
| ドキュメントサイト | 作業用の複製でビルドに成功（リンクとアンカーの破損なし）。docs コンテナでは実行できなかった |

## Tests

| 対象 | 結果 |
|------|------|
| バックエンド `test`（ユニット、結合、PBT） | 150 件成功、失敗 0、スキップ 0 |
| `spotlessCheck`、`checkstyleMain` | 成功（既存の警告 2 件） |
| フロントエンド `test` | 83 件成功 |
| `pnpm lint`、`pnpm format:check` | 成功 |
| 画面と PostgreSQL の確認 | Code Generation で実施（`../resource-keyword-search/code/summary.md`）。このステージでは再実施していない |
| Playwright の E2E | 未実行（この作業では追加していない） |
| 性能、セキュリティ、契約テスト | 対象外 |

## 課題シートとの対応

| 課題シートの項目 | 確認 |
|------|------|
| RES-01 名称・説明の部分一致 | `ResourceControllerTest` の `KeywordSearch` |
| RES-02 大文字小文字を区別しない | 同上、画面確認 |
| RES-03 入力欄と URL パラメータ | 画面確認、`resources.test.ts` |
| RES-04、受入条件：AND 条件 | `KeywordSearch`（カテゴリ、期間）、画面確認（カテゴリ） |
| 受入条件：空にして解除 | 画面確認 |
| 受入条件：未指定時は変わらない | 既存テストが無修正で成功 |
| 受入条件：既存テストが成功 | `./gradlew test` |
| 受入条件：ユニットテストの追加 | `ResourceSearchKeywordTest`、`ResourceSearchKeywordPropertyTest`、`ResourceServiceTest` |
| 更新が必要な spec | `api-spec.md`、`screen-spec.md` を更新 |

## PBT Compliance

PBT-08 適合（シードを出力し、CI の `./gradlew test` に含まれる）。他の必須ルールは Code Generation で適合。

## 残っている点

- 実データで複数ページに分かれた状態のページ移動と、ADMIN の画面は未確認
- 入力して送信せずに「リセット」を押すと、入力欄の文字が残る場合がある
- docs コンテナの再起動の原因は未調査

## Overall

ビルドと自動テストは成功。CI は未実行（未 push のため）。
