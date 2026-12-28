# Code Generation Plan: resource-keyword-search

この計画が、Code Generation の唯一の手順書である。

## ユニットの文脈

- **対象**: `GET /api/resources` のキーワード検索と、`/resources` の入力欄（要件 `KW-01` から `KW-07`）。ユーザーストーリーは作っていないため、要件 ID で追跡する。
- **依存**: 他のユニットはない。DB のスキーマと Flyway は変えない。
- **契約**: `keyword`（任意、前後の空白を除いて 100 文字以内、超過は `400` と `VALIDATION_ERROR`）。`api-spec.md` と `screen-spec.md` は更新済み。
- **順序**: バックエンド、フロントエンドの順。

## 計画前に確認した事項

| 項目 | 結果 |
|------|------|
| Spring Data JPA 4.0.5 の `Specification` | `toPredicate(root, query, builder)` をラムダで書ける。`JpaSpecificationExecutor` に `findAll(spec)` と `findAll(spec, pageable)` がある |
| シードによる再現 | `@Property(seed = "...")` で再現できる（jqwik 1.9.3 で確認） |
| ジェネレーターの置き場所 | 既存の共通テストコードがある `com.example.bookflow.support` に置く |
| jqwik のバージョン | 1.9.3（1.10.2 は AI エージェント向けの文を出力するため、ユーザーの判断で変更） |

## 手順

パスの `…` は `src/main/java/com/example/bookflow`（テストは `src/test/java/com/example/bookflow`）。

### 準備

- [x] Step 1: 変更前に `backend` の `./gradlew test` と、`frontend` の `pnpm test` を実行し、結果を基準として記録する
- [x] Step 2: `backend/build.gradle.kts` に `testImplementation("net.jqwik:jqwik:1.9.3")` と、`*PropertyTest` の標準出力だけを出す `addTestOutputListener` を追加する。`backend/.gitignore` に `.jqwik-database` を追加する（`PBT-08`、`PBT-09`）

### 業務ロジック

- [x] Step 3: `backend/…/application/ResourceSearchKeyword.java` を新規作成する。`of(raw)`、`value()`（正規化済みの値）、`likePattern()`（小文字化は `Locale.ROOT`）、`escapeLike(String)`（BR-01 から BR-04、`KW-02`、`KW-05`）
- [x] Step 4: テストを新規作成する（`PBT-02`、`PBT-03`、`PBT-07`、`KW-05`）
  - `backend/…/support/SearchKeywordArbitraries.java`：検索文字列のジェネレーター（`%`、`_`、`\`、半角と全角の空白、タブ、日本語、絵文字。長さ 0 から 150 と境界値）
  - `backend/…/application/ResourceSearchKeywordPropertyTest.java`：次の性質
    - `escapeLike`：往復（テスト専用の `unescape`）
    - `escapeLike`：エスケープされていない特殊文字が残らない
    - `escapeLike`：特殊文字がなければ変化せず、長さは元の長さに特殊文字の数を足した値
    - 正規化：2 回適用しても同じ
    - 正規化：結果は前後に空白がなく 1 から 100 文字。100 を超える入力は例外
    - LIKE 照合のオラクル：`t` は独立に生成するほか、`prefix + s + suffix` と、`s` の特殊文字を別の文字に置き換えた値も生成し、一致と不一致の両方を試す
  - `backend/…/application/ResourceSearchKeywordTest.java`：具体例

### リポジトリ層

- [x] Step 5: `backend/…/domain/ResourceSpecifications.java` を新規作成し、`ResourceRepository.java` に `JpaSpecificationExecutor<Resource>` を追加する（BR-05、BR-06、`KW-01`、`KW-04`）

### サービス層と API 層

- [x] Step 6: `ResourceService.java` に 6 引数の `list` を追加し、5 引数の版は委譲にする。`keyword` ありの経路（ページあり、空き確認あり）を足す（BR-07 から BR-10、BR-12、`KW-06`）
- [x] Step 7: `ResourceServiceTest.java` に、経路の選択のテストを追加する。既存の 4 件は変えない
- [x] Step 8: `ResourceController.java` に `keyword` を追加し、Javadoc を更新する（`KW-01`）
- [x] Step 9: `ResourceControllerTest.java` に、専用のシードを持つ `@Nested` クラスを追加する。名称と説明の一致、大文字小文字、`description` が `NULL`、カテゴリと期間とロールの AND、`%`・`_`・`\` の文字検索、101 文字で 400、ページの件数、`keyword` なしの結果の部分集合になること、全件に一致するキーワードでは `keyword` なしと同じ集合になること（カテゴリ、ロール、期間の組み合わせ）、空白だけの `keyword` が未指定と同じ結果になること、SQL に値が埋め込まれないこと（テスト内で `org.hibernate.SQL` の Logback ロガーに `ListAppender` を付けて DEBUG にし、終了時に戻す。別の Spring コンテキストは作らない）
- [x] Step 10: `./gradlew spotlessApply` のあと、`test`、`spotlessCheck`、`checkstyleMain` を実行する。シードがコンソールに出ることを確認する

### フロントエンド

- [x] Step 11: `frontend/src/server/actions/resources.ts` に `keyword` を追加する
- [x] Step 12: `ResourceFilterForm.tsx` に入力欄（ラベル「キーワード」、`maxLength={100}`、`data-testid="resource-filter-keyword-input"`、全幅）と `defaultKeyword` を追加し、送信時に前後の空白を除いて付ける（FR-01、FR-02、FR-04、`KW-03`）
- [x] Step 13: `resources/page.tsx` に `keyword` の受け渡しと、0 件メッセージの出し分けを追加する（FR-05、`KW-07`）
- [x] Step 14: `frontend/tests/unit/server/actions/resources.test.ts` に、`keyword` がクエリに載る場合と載らない場合のテストを追加する（`%` を含む値がそのまま届くことも確認する）。コンポーネントのテストは追加しない（既存になく、分岐が少ないため）
- [x] Step 15: `pnpm test`、`pnpm lint`、`pnpm format:check`、`pnpm build` を実行する
- [x] Step 16: 画面を確認する（開発用ロール別ログインボタンを使う）。絞り込み、空にして解除、入力欄の初期値、ページ移動での保持、0 件メッセージ 4 種、`%`・`_`・`\` の検索（`KW-03`、`KW-07`）。PostgreSQL につないだ環境で実行できなければ、未確認と記録する（実データでの複数ページの移動は未確認。詳細は `code/summary.md`）

### まとめ

- [x] Step 17: `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md` に、変更ファイル、テスト結果、PBT の適合状況を記録する

## 対象外

- DB のマイグレーション、デプロイの成果物、README の更新（該当する変更がない）
- ドキュメントサイトのビルドの確認は、Build and Test で扱う
