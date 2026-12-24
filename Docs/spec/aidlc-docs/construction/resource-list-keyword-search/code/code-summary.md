# Code Summary: resource-list-keyword-search

リソース一覧にキーワード検索（`keyword`）を追加した変更の要約。根拠は `construction/plans/resource-list-keyword-search-code-generation-plan.md`。

## コミット

| コミット | 内容 |
|---------|------|
| `e526e7f0` docs(spec) | `api-spec.md`、`screen-spec.md` |
| `de9d6779` feat(backend) | `backend/` 以下 6 ファイル |
| 未コミット | `frontend/` 以下 4 ファイル（ブロック D・E） |

## 新規ファイル（1）

| ファイル | 内容 |
|---------|------|
| `backend/.../domain/ResourceSpecifications.java` | `search(category, keyword, activeOnly)`。名称・説明の部分一致（OR）。`\` `%` `_` をエスケープし、列と検索語の両方を `LOWER` で小文字化 |

## 変更ファイル（10）

| ファイル | 変更 |
|---------|------|
| `docs-next/docs/spec/api-spec.md` | `keyword` パラメータ行、扱いの注記、一覧表の説明 |
| `docs-next/docs/spec/screen-spec.md` | 画面一覧表の説明、キーワード入力欄の行 |
| `backend/.../domain/ResourceRepository.java` | `JpaSpecificationExecutor<Resource>` を継承に追加（派生クエリ 6 本は不変） |
| `backend/.../application/ResourceService.java` | `normalizeKeyword`、`list` に `keyword` 引数、keyword ありなら Specification 経路 |
| `backend/.../presentation/ResourceController.java` | `keyword` の `@RequestParam`（加工なし） |
| `backend/.../ResourceServiceTest.java` | 既存 4 か所に `null` を追加、`NormalizeKeyword` 9 本、`ListWithKeyword` 7 本 |
| `backend/.../ResourceControllerTest.java` | `@Nested KeywordSearch` 19 本（既存部分は変更なし） |
| `frontend/src/server/actions/resources.ts` | `keyword` をクエリへ（空では載せない） |
| `frontend/src/app/(authenticated)/resources/page.tsx` | `keyword` を Server Action とフォームへ渡す |
| `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` | 全幅の入力欄、送信時に `trim`、空なら付けない |
| `frontend/tests/unit/server/actions/resources.test.ts` | 2 ケース追加 |

`requirements.md` は更新していない（要件で確定）。

## テスト

- BE: `ResourceServiceTest`（経路の分岐、正規化、占有除外）、`ResourceControllerTest`（H2 の実 DB で、名称一致・説明一致・NULL・大文字小文字・`%` `_` のリテラル扱いなど）。
- FE: `keyword` がクエリに載ること、未指定と空文字では載らないこと。
- 変異確認: BE でエスケープを外すと `%` `_` のテストが落ちる。FE で `keyword` 行を外すと「載る」テストが落ちる。いずれも元に戻して pass を確認済み。
- 検証結果: BE は spotlessCheck・checkstyle・対象テストが成功。FE は `pnpm test resources` 13 件 pass、lint・format:check・tsc は指摘なし。

## 設計との差異

- 実質的な差異なし。
- 計画書の Step 8 の参照先の誤り（Step 14 → Step 17）を修正した。
- 全角スペースはソースに直接書かず、テストで `Character.toString(0x3000)` を使った（可読性のため）。

## Build and Test での検証結果

- PostgreSQL での実行（`lower(?)` を含むクエリ）: 18 ケースすべて期待どおり。
- ブラウザでの `/resources` 手動確認: キーワード欄の表示、絞り込み、リロード後の入力値の保持、カテゴリ・期間との併用、空欄での解除、ADMIN と一般社員の差は問題なし。
- 仕様書のビルド確認は PR の CI（Docs Check (docs-next)）で代替する。

## 別課題: 「リセット」で入力欄が戻らない場合がある

- 「リセット」で入力欄が空に戻る場合と戻らない場合がある。キーワード欄だけでなく、既存のカテゴリと日時の欄も同じ。
- 非制御の入力欄が URL の変化で更新されない、既存フォームの挙動と見立てている。
- Functional Design の Q2 の決定どおり、今回は修正しない（`ResourceFilterForm.tsx` の `handleReset` は変更していない）。STEP-03 では消えることを確認していたが、今回は再現した。

## 既存の指摘（今回の対象外）

- `ResourceFilterForm.tsx` の `React.FormEvent` は IDE が非推奨と指摘する。既存行で、スコープ外のため触れていない。
