# Code Generation Plan: resource-keyword-search

この計画が、Code Generation の唯一の根拠である。承認後は、ここに書かれた順序とファイルのとおりに実装する。ブラウンフィールドなので、既存ファイルは直接修正し、コピーを作らない。

## Unit Context

- **作業単位**: リソース一覧のキーワード検索（課題シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`、Issue #23）
- **ワークスペースのルート**: `/workspace`（アプリのコードはここの既存構成に置く。`Docs/spec/aidlc-docs/` には置かない）
- **入力**: 要件定義書（FR-01〜12、NFR-01〜06）、Functional Design（BR-01〜12、`ResourceSpecifications`、フォームの構成）
- **ユーザーストーリー**: なし（スキップ）。トレーサビリティは FR と BR で取る
- **依存**: 他の作業単位なし。frontend は backend の `GET /api/resources?keyword` に依存する
- **データベース**: 変更なし（マイグレーション不要）
- **サービス境界**: `GET /api/resources` の任意パラメータの追加（後方互換）

## 生成ステップ

テストコードは、このステージで作成する。実行（ビルド、全テスト、検証）は、次の Build and Test で行う。各ステップの終了時に、コンパイルと整形のみ確認する。

### Part A: 仕様（Spec-first。実装より先）

- [x] **Step 1: 仕様の更新（`/update-spec`）** - 編集と `last_updated` の更新は完了。`scripts/build-docs.sh` は docs コンテナが `npm ci` で再起動を繰り返しているため未実行（リンク・アンカーの追加はなし）。コンテナが復帰したら、Build and Test で実行する
  - 変更: `docs-next/docs/spec/api-spec.md` の §GET /api/resources。クエリパラメータ表に `keyword` を追加し、リクエスト例に `keyword` を加え、補足に「他の条件と AND」「`%` `_` `\` は文字として扱う」「前後の空白は除去しない」「空文字は未指定」を書く
  - 変更: `docs-next/docs/spec/screen-spec.md` の §/resources。UI 要素表に「キーワード入力欄」の行を追加する
  - 両ファイルの `last_updated` を更新する
  - 確認: `bash scripts/build-docs.sh`（リンク・アンカーの破損確認）
  - 対応: FR-11、BR-01〜BR-12

### Part B: backend

- [x] **Step 2: Repository 層の生成**
  - 新規: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`（`keywordContains`、`isActive`、`hasCategory`。BR-02〜BR-05）
  - 変更: `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`（`JpaSpecificationExecutor<Resource>` を継承に追加。既存の派生クエリメソッドは変えない。BR-08）
- [x] **Step 3: ビジネスロジックの生成**
  - 変更: `backend/src/main/java/com/example/bookflow/application/ResourceService.java`
    - `list(category, keyword, from, to, isAdmin, pageable)` に引数を追加
    - `keyword` が null のときは、既存の取得方法のまま（BR-08）
    - `keyword` があるときは、`Specification`（キーワード AND ロール AND カテゴリ）で取得（BR-06、BR-07、BR-09）。期間指定のときは、候補の取得に反映する
    - Service では、空文字の判定も trim もしない（BR-01 は Controller の責務）
- [x] **Step 4: API 層の生成**
  - 変更: `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`
    - `@RequestParam(required = false) String keyword` を追加
    - 空文字のとき null にして Service に渡す（BR-01）。それ以外は変更しない
    - Javadoc を更新
- [x] **Step 5: backend のテスト（作成）**
  - 変更: `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`
    - 既存の `list` の呼び出し 4 か所に `keyword` 引数（null）を追加
    - 追加: キーワード指定で `Specification` 経路が使われ、既存の派生クエリは呼ばれない。キーワードと期間指定の併用で占有済みが除外される。空白だけのキーワードも、そのまま `Specification` 経路に渡る
  - 変更: `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`（H2 の結合テスト）
    - 追加: 名称一致、説明一致（大文字小文字違い）、一致なし、カテゴリとの AND、期間指定との併用（占有は除外、隣接は含む）、一般ユーザーは無効なリソースが出ず ADMIN は出る、`%` `_` `\` のリテラル扱い、空文字は未指定、空白のみは空白を含むリソースの検索
  - 対応: FR-12、BR-01〜BR-10
- [x] **Step 6: backend の整形とコンパイル確認**
  - `./gradlew spotlessApply compileJava compileTestJava`（実行のみ。テストの実行は Build and Test）

### Part C: frontend

- [x] **Step 7: フロントエンドコンポーネントの生成**
  - 変更: `frontend/src/server/actions/resources.ts`（`ListResourcesParams` に `keyword?`。空でないときだけクエリに含める）
  - 変更: `frontend/src/app/(authenticated)/resources/page.tsx`（`SearchParams` に `keyword`、Action とフォームへの受け渡し、0 件メッセージの出し分け。BR-12）
  - 変更: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`（キーワード入力欄をフォーム先頭に 1 行幅で追加。trim しない。空文字のときだけ `keyword` を付けない。BR-11）
  - 自動化への配慮: 新しい入力欄に `data-testid="resource-filter-keyword-input"` を付ける
  - 対応: FR-08〜FR-10
- [x] **Step 8: frontend のテスト（作成）**
  - 変更: `frontend/tests/unit/server/actions/resources.test.ts`
    - 追加: `keyword` がクエリに載る、未指定または空のときは載らない、空白を含む値が変えられずに渡る
  - 備考: ページとフォームのコンポーネントテストは、既存にその仕組みがないため追加しない
- [x] **Step 9: frontend の整形・lint 確認**
  - `pnpm format`、`pnpm lint`（実行のみ。単体テストの実行は Build and Test）

### Part D: ドキュメント

- [x] **Step 10: コード生成の要約の作成**
  - 新規: `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/code-summary.md`（変更したファイル、新規ファイル、テストの一覧。markdown のみ）

## 対象外（この計画で作らないもの）

- 新しいマイグレーション、インデックス（データモデルの変更なし）
- デプロイ用の成果物（インフラの変更なし）
- ページ・フォームのコンポーネントテスト（既存の仕組みなし）
- E2E テスト（既存は 1 spec で、CI 対象外）

## ステップの合計

10 ステップ。仕様 1、backend 5、frontend 3、ドキュメント 1。

## 品質確認（Build and Test で実施）

`./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check`、課題シートの受入条件の確認
