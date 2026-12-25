# Code Generation Plan: resource-list-filter

このファイルが Code Generation の唯一の手順書。

## Unit Context
- **実装する要件**: RES-01〜07（inception/requirements/requirements.md）
- **ストーリー**: なし（User Stories は省略）
- **他ユニットへの依存**: なし
- **API 契約**: `GET /api/resources` に任意の `keyword` を追加（後方互換）
- **DB**: 変更なし
- **パス**: `BE` = backend/src/main/java/com/example/bookflow、`BET` = backend/src/test/java/com/example/bookflow

## 設計方針
- `ResourceSpecifications` を `BE/domain` に置き、「有効のみ」「カテゴリ」「キーワード」の条件を組み合わせる
- 一覧の 2 経路（期間指定の有無）はどちらも同じ Specification を使う
- 不要になる `ResourceRepository` の派生クエリ 8 個は削除する（`findByIdForUpdate` は残す）
- そのため `ResourceServiceTest` のモック設定と `list` の引数は書き換える。期待する結果（アサーション）は変えない
- キーワードは前後の空白を除き（全角を含む）、`\` `%` `_` をエスケープし、name と description を小文字化して比較する

## Steps

### 仕様
- [x] Step 1: `/update-spec` で api-spec.md（`keyword` と挙動）と screen-spec.md（入力欄、0 件時の表示）を更新する [RES-01〜07]

### Repository Layer
- [x] Step 2: `BE/domain/ResourceSpecifications.java` を新規作成する [RES-01, 02, 05〜07]
- [x] Step 3: `BE/domain/ResourceRepository.java` に `JpaSpecificationExecutor` を追加し、派生クエリ 8 個を削除する

### Business Logic
- [x] Step 4: `BE/application/ResourceService.java` の `list` に `keyword` を追加し、2 経路を Specification に置き換える [RES-04]
- [x] Step 5: `BET/application/ResourceServiceTest.java` を追随させ、キーワード指定時のテストを追加する
- [x] Step 6: `BET/domain/ResourceSpecificationsTest.java` を新規作成し、空白の除去とエスケープを単体テストする

### API Layer
- [x] Step 7: `BE/presentation/ResourceController.java` に `keyword` を追加する [RES-01]
- [x] Step 8: `BET/presentation/ResourceControllerTest.java` に検索の結合テストを追加する（名称、説明、大文字小文字、カテゴリと期間の AND、全角空白、`%` `_`、inactive の非表示、件数）

### Frontend
- [x] Step 9: `frontend/src/server/actions/resources.ts` に `keyword` を追加する
- [x] Step 10: `ResourceFilterForm.tsx` にキーワード入力欄を追加する（`data-testid="resource-filter-keyword-input"`）[RES-03]
- [x] Step 11: `resources/page.tsx` で `keyword` を受け渡し、指定時の 0 件表示を「条件に一致するリソースがありません。」にする
- [x] Step 12: `frontend/tests/unit/server/actions/resources.test.ts` に、`keyword` がリクエストに載ることのテストを追加する

### まとめ
- [x] Step 13: `Docs/spec/aidlc-docs/construction/resource-list-filter/code/summary.md` を作成する

## 対象外
- DB マイグレーション、デプロイ成果物、依存の追加
- 「リセット」後の表示の残り
- コミットと PR（依頼があったときに `/commit-push`、`/create-pr` で行う）

テストの実行は Build and Test で行う。
