# Build and Test Summary

実行日: 2026-12-24。対象ブランチの HEAD は `bd02b8d5`。

## Build Status

- **Build Tool**: Gradle（BE）、pnpm（FE）
- **Build Status**: 成功（BE `spotlessCheck` `checkstyleMain` `checkstyleTest` `test`、FE `lint` `format:check` `tsc --noEmit`）
- **Build Artifacts**: なし（ビルド成果物は作っていない。`pnpm build` は実行していない）
- **Checkstyle**: 警告のみ（main 2 件で変化なし、test 161 件。うち 35 件が今回追加したテストのメソッド名形式で、既存と同種）

## Test Execution Summary

### Unit Tests

| 層 | 合計 | 成功 | 失敗 | スキップ |
|----|------|------|------|----------|
| BE（JUnit、H2） | 158 | 158 | 0 | 0 |
| FE（Vitest、MSW） | 82 | 82 | 0 | 0 |

- 今回の追加分: BE 35 件、FE 2 件。
- 変異確認: BE はエスケープ除去で `%` `_` のテストが、FE は `keyword` 行の削除で「載る」テストが失敗することを確認し、元に戻した。
- **Status**: Pass

### Integration Tests（PostgreSQL 上の実バックエンド、読み取りのみ）

- 実施: `bootRun` を PostgreSQL（`postgres:5432`）で起動し、開発用トークンで `GET /api/resources` を 18 ケース実行した。実行後にバックエンドを停止し、トークンを削除した。
- 結果: 18 ケースすべて期待どおり（HTTP 200）。

| 確認 | 結果 |
|------|------|
| 名称一致（`会議室` 6 件、`プロジェクター` 2 件） | 期待どおり（`プロジェクター` は名称一致の `プロジェクターA` と、説明一致の `第1会議室` の 2 件） |
| 説明のみ一致（`ホワイトボード`） | 1 件（第1会議室） |
| 大文字小文字（`4K` と `4k`） | どちらも 1 件（`プロジェクターA`） |
| `%`、`_`、`\` | いずれも 0 件（リテラル扱い） |
| 半角・全角の空白のみ | 全件 8 件（未指定と同じ） |
| 前後に空白（` 会議室　`） | `会議室` と同じ 6 件 |
| `keyword` + `category`（ROOM / EQUIPMENT） | 6 件 / 0 件（AND 条件） |
| `keyword` + `from`/`to` | 6 件（占有除外と併用可） |
| `keyword` + `size=1&page=1` | `totalElements` 6、2 件目を返す |
| ADMIN で `会議室` | 7 件（無効な第4会議室を含む。MEMBER は 6 件） |
| 該当なし | 0 件 |

- 注: 確認用のデータは書き込んでいない。
- **Status**: Pass

### Performance Tests

- N/A（要件に性能目標がない。データ量が小さく、全文検索の導入は対象外）

### Additional Tests

- **Contract Tests**: N/A
- **Security Tests**: N/A（拡張は無効。`%` `_` `\` のエスケープは上記と H2 のテストで確認済み）
- **E2E Tests**: 新設しない（要件で確定）

### ブラウザでの `/resources` 手動確認（ユーザーが実施。2026-12-24）

手順は `integration-test-instructions.md` の「2. ブラウザでの手動確認」。

| 確認 | 結果 |
|------|------|
| キーワード欄の表示 | 問題なし |
| 絞り込み | 問題なし |
| リロード後の入力値の保持 | 問題なし |
| カテゴリ・期間との併用 | 問題なし |
| 空欄での解除 | 問題なし |
| ADMIN と一般社員の差 | 問題なし |
| 「リセット」後の入力欄 | 空に戻る場合と戻らない場合がある（下記） |

- **Status**: Pass（「リセット」を除く）

#### 別課題として記録: 「リセット」で入力欄が戻らない場合がある

- **現象**: 「リセット」を押しても、入力欄が空に戻る場合と戻らない場合がある。キーワード欄だけでなく、既存のカテゴリと日時の欄も同じ挙動。
- **原因の見立て**: 入力欄が非制御（`defaultValue`）のため、URL が変わっても入力欄の表示が更新されない場合がある。既存フォームの挙動で、今回の変更で入った問題ではない。
- **扱い**: Functional Design の Q2 の決定どおり、今回は修正しない。別課題として扱う。STEP-03（PR #222）では消えることを確認していたが、今回は再現した。
- **別課題の起票**: まだ起票していない（必要なら `/create-issue`）。

## 未実施

- **仕様書のビルド確認**: ローカルでは実行できない。PR の CI（Docs Check (docs-next)）で確認する。

## Overall Status

- **Build**: 成功
- **All Tests**: Pass（自動テスト、PostgreSQL での API 確認、ブラウザでの手動確認）
- **Ready for Operations**: Yes。PR の CI で `CI Frontend`、`CI Backend`、`Docs Check` が通ること。「リセット」の挙動は別課題

## Next Steps

1. AI-DLC の記録ファイル（`Docs/spec/`）を別コミットでコミットする（`/commit-push`）
2. PR を作る（`/create-pr`）。PR の CI で Docs Check を確認する
3. 「リセット」の挙動を別課題として扱う
