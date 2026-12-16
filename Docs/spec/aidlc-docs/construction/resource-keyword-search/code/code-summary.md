# Code Summary: resource-keyword-search

Functional Design（BR-01〜12）と Code Generation 計画（10 ステップ）に基づいて生成した、変更の一覧。テストの実行結果は、Build and Test の成果物に記録する。

## 仕様（Spec-first）

- Modified: `docs-next/docs/spec/api-spec.md` - `GET /api/resources` に `keyword` を追加（パラメータ表、リクエスト例、補足）
- Modified: `docs-next/docs/spec/screen-spec.md` - `/resources` の UI 要素に「キーワード入力欄」を追加

## backend

- Created: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java` - 検索条件の部品（`keywordContains`、`isActive`、`hasCategory`）。`%` `_` `\` をエスケープして文字として扱う（BR-05）
- Modified: `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - `JpaSpecificationExecutor<Resource>` を継承。既存の派生クエリメソッドは変更なし
- Modified: `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list` に `keyword` を追加。null のときは既存の取得方法、指定時は `Specification`（キーワード AND ロール AND カテゴリ）。期間指定のときは候補の取得に反映
- Modified: `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `keyword` を受け取り、空文字を null にして Service に渡す（BR-01）

## frontend

- Modified: `frontend/src/server/actions/resources.ts` - `keyword` を、空でないときだけクエリに含める（trim しない）
- Modified: `frontend/src/app/(authenticated)/resources/page.tsx` - `keyword` の受け渡し、0 件メッセージの出し分け（BR-12）
- Modified: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - キーワード入力欄（フォーム先頭、1 行幅、`data-testid="resource-filter-keyword-input"`）。空文字のときだけ `keyword` を付けない

## テスト

- Modified: `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - 既存の `list` 呼び出し 4 か所に引数を追加。追加: `Specification` 経路の使用、既存の派生クエリが呼ばれないこと、空白だけのキーワードが trim されないこと、期間指定との併用
- Modified: `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - H2 の結合テスト。追加: 名称一致、説明一致（大文字小文字違い）、説明が null の行、カテゴリとの AND、期間指定との併用、一般ユーザーと ADMIN の違い、`%` `_` `\` のリテラル扱い、空文字は未指定、空白のみと末尾の空白
- Modified: `frontend/tests/unit/server/actions/resources.test.ts` - `keyword` がクエリに載る、未指定または空文字のときは載らない、空白を含む値が trim されずに渡る
- Created: `frontend/tests/unit/resources/ResourceFilterForm.test.tsx` - フォームのコンポーネントテスト（キーワードを入力して送信すると `keyword` が URL に付く、空にすると付かない、空白を trim しない、リセット）。AI レビュー（観点 2）の指摘を受けて追加
- Created: `frontend/tests/unit/resources/resources-page.test.tsx` - ページのテスト（0 件時の文言の出し分け、`keyword` の受け渡しと入力欄の初期値）。同上

## 確認済み（生成時）

- `./gradlew spotlessApply compileJava compileTestJava` が成功
- `pnpm format:check`、`pnpm lint`、`tsc --noEmit` が成功
- 複製ファイル（`*_modified` など）は作っていない

## 未実施（Build and Test で実施）

- backend と frontend のテストの実行
- `./gradlew spotlessCheck`、`checkstyleMain`
- `bash scripts/build-docs.sh`（docs コンテナが `npm ci` で再起動を繰り返しているため、生成時は未実行）
- 画面での動作確認
