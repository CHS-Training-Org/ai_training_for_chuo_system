# Code Generation Plan：resource-keyword-search

この計画を、Code Generation の唯一の実行手順とする。

## Unit Context

- **対象**：`requirements.md`（AI-DLC 要件書）の FR-01〜FR-08。User Stories は省いたため、FR 番号で追跡する
- **依存**：他のユニットへの依存はない
- **契約**：`GET /api/resources` に任意の `keyword` を追加する（後方互換）
- **DB**：変更しない

## Steps

### 仕様（Spec-first）

- [x] **Step 1**：`docs-next/docs/spec/api-spec.md` に `keyword` と挙動を追記（FR-01、02、04〜07）
- [x] **Step 2**：`docs-next/docs/spec/screen-spec.md` の `/resources` にキーワード入力欄を追記（FR-03、08）
- [x] **Step 3**：`docs-next/docs/spec/requirements.md` の UC-02 に `RES-09` を追加（FR-01、02）。3 ファイルの `last_updated` を更新する

### Backend

- [x] **Step 4**：`domain/ResourceRepository.java` に検索メソッド `searchByKeyword`（ページあり、全件）を追加（FR-01、02、04、05）
  - 条件：`(:category IS NULL OR category) AND (:activeOnly = false OR isActive) AND (LOWER(name) LIKE :pattern OR LOWER(description) LIKE :pattern)`
  - エスケープ文字は `!`
- [x] **Step 5**：`application/ResourceService.java`（FR-05〜07）
  - `list(category, keyword, from, to, isAdmin, pageable)` にする
  - `strip()` して空なら未指定。小文字化し、`!` `%` `_` をエスケープして前後に `%` を付ける
  - 未指定なら今の Repository メソッド、指定ありなら `searchByKeyword`。2 経路の両方に対応する
- [x] **Step 6**：`presentation/ResourceController.java` に `@RequestParam(required = false) String keyword` を追加し、Javadoc を更新（FR-01）
- [x] **Step 7**：`ResourceServiceTest` の既存呼び出しに `null` を追加し、次のテストを追加
  - エスケープ、空白の除去、空白だけなら既存メソッド、`from`/`to` との併用
- [x] **Step 8**：`ResourceControllerTest`（H2）に次のテストを追加
  - 名称一致、説明一致、大文字小文字、説明が null、`%` と `_`、カテゴリとの AND、`from`/`to` との AND、MEMBER に無効リソースを出さない

### Frontend

- [x] **Step 9**：`server/actions/resources.ts` の `listResourcesAction` に `keyword` を追加（FR-03）
- [x] **Step 10**：`resources/ResourceFilterForm.tsx` にキーワード入力欄を追加（FR-03、06）
  - `data-testid="resource-filter-keyword-input"`
  - 前後の空白を除いて、空でなければ URL に付ける
  - URL の値が変わったら入力欄の表示も合わせる（リセット対策）
- [x] **Step 11**：`resources/page.tsx` で `keyword` を受け取り、Action とフォームに渡す。0 件の文言は変えない（FR-03、08）
- [x] **Step 12**：`tests/unit/server/actions/resources.test.ts` に、`keyword` がクエリに付くことを確認するテストを追加

### まとめ

- [x] **Step 13**：`Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md` に変更内容を記録

## 実行しないこと

- DB マイグレーション、新しい依存ライブラリ、デプロイ関連の変更はない
- テストと lint の実行は、次の Build and Test で行う
- コミットと PR 作成は行わない
