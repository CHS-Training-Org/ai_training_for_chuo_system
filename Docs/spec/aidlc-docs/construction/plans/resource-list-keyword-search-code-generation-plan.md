# Code Generation Plan: resource-list-keyword-search

この計画が Code Generation の唯一の根拠である。Part 2 では、ここに書かれたことだけを、番号順に実行する。

## ユニットの文脈

- **ユニット**: `resource-list-keyword-search`（縦切り 1 ユニット、Issue #23）。ストーリーはなし（User Stories をスキップ）。対応する要件は `requirements.md` の FR-01〜10、NFR-01〜07
- **入力**: 設計成果物 `construction/resource-list-keyword-search/functional-design/`（4 ファイル）、`requirements.md`、`execution-plan.md`（承認時の制約 2 点）
- **他ユニットへの依存**: なし
- **インターフェースの変更**: `GET /api/resources` に任意の `keyword` を追加（後方互換）。`ResourceService.list` の引数に `keyword` を追加（呼び出し元は Controller 1 か所とテスト 4 か所）
- **データベース**: 変更なし（マイグレーションなし）
- **コードの場所**: ワークスペース直下の `backend/` と `frontend/`、仕様書は `docs-next/docs/spec/`。`Docs/spec/aidlc-docs/` にはコードを置かない
- **更新しないもの**: `ResourceRepository` の既存の派生クエリ 6 本、`PaginationNav`、`requirements.md`（仕様書）、`ResourceControllerTest` の既存のテストと既存の `@BeforeEach` / `@AfterEach`

## 文章と書式の規約

- 仕様書は `docs-next/CLAUDE.md` の文章規範に従う。`spec/` の地の文はである調、表のセルは体言止めか常体、ダッシュと並列の中黒は使わない（「名称と説明」と書く）
- 仕様書の `last_updated` は当日の日時に更新する
- Java は Spotless（google-java-format）と Checkstyle、FE は oxfmt と oxlint に従う。テスト名は `methodName_condition_expectedBehavior`（ADR-018）
- 新しい入力欄には `data-testid="resource-filter-form-keyword-input"` を付ける（`{component}-{element-role}` の形）

## 実行ステップ

> **承認時の条件**: ブロック A（Step 1〜3）が終わった時点で一度止まる。ユーザーが仕様書の差分を確認し、先にコミットしてから、ブロック B 以降に進む。コミットはユーザーが行う（AI は行わない）。

### A. 仕様書（Spec-first。実装より先）

- [x] **Step 1**: `/update-spec` を起動し、`docs-next/docs/spec/api-spec.md` §`GET /api/resources` を更新する
  - クエリパラメータ表に `keyword`（string、任意）を足す。説明: `name` または `description` への部分一致（大文字小文字を区別しない）
  - 表の下の注記に次を足す: 前後の空白（全角スペースを含む）を除去すること、除去後に空なら未指定として扱うこと、`%` `_` `\` はリテラルとして扱うこと、空白で語を分割しないこと、他の条件と AND で組み合わせること
  - リクエスト例に `keyword` を足す。`last_updated` を更新する
- [x] **Step 2**: `docs-next/docs/spec/screen-spec.md` §`/resources` の UI 要素表に「キーワード入力欄」の行を足す（絞り込む送信で `keyword` を付与する、空にして送信すると条件が解除される、カテゴリと空き確認と AND）。`last_updated` を更新する
- [x] **Step 3**: 仕様書の整合を確認する（一覧表と本文、アンカー、総数表記）。`requirements.md` は更新しない

### B. バックエンド

- [x] **Step 4**: `backend/.../domain/ResourceSpecifications.java` を新規作成する（`search(category, keyword, activeOnly)`）。business-rules.md の BR-02〜06 を実装する。Spring Boot 4.0 系の `Specification` の API の形はコンパイルして確認する
- [x] **Step 5**: `backend/.../domain/ResourceRepository.java` を、`JpaSpecificationExecutor<Resource>` を継承に加える形で更新する（既存の派生クエリは変更しない）
- [x] **Step 6**: `backend/.../application/ResourceService.java` を更新する
  - `public static String normalizeKeyword(String)`（BR-01、`strip()`）を追加
  - `list` の引数に `String keyword`（`category` の次）を追加し、`listPaginated`、`listWithAvailabilityFilter`、`fetchAllCandidates` に正規化後の `keyword` を渡す。`keyword` が `null` の分岐は既存のコードをそのまま通す（BR-07）
- [x] **Step 7**: `backend/.../presentation/ResourceController.java` を更新する（`@RequestParam(required = false) String keyword` を追加して Service に渡す。Javadoc に `keyword` を追記）
- [x] **Step 8**: ここまでの変更ファイルの一覧を控える（Step 17 の `code-summary.md` の材料にする）

### C. バックエンドのテスト

- [x] **Step 9**: `ResourceServiceTest` を更新する
  - 既存の `list(...)` の呼び出し 4 か所に `null`（`keyword`）を足す。期待結果は変えない
  - `normalizeKeyword` の入出力（business-rules.md の表。`null`、空文字、半角のみ、全角のみ、混在、前後の空白付き、全角の前後付き、内側の空白、`%` を含む）を検証するテストを足す
  - 経路の分岐 4 通り（`keyword` なし/あり × `from`/`to` なし/あり）を Mockito の `verify` で検証するテストを足す。`keyword` が空白のみのときは、`Specification` 版を呼ばない（`never()`）ことを検証する
- [x] **Step 10**: `ResourceControllerTest` に `@Nested` クラスを足す（既存の部分は変更しない）
  - 専用の `@BeforeEach` / `@AfterEach` で、キーワード用のリソース（名称と説明は「新会議室」「新しい会議室」と既存の seed に一致しない固有の語）と、`from`/`to` 検証用の占有予約を、固定 ID で入れて消す。`@AfterEach` では予約を先に消す
  - 検証: 名称一致、説明一致、`description` が NULL、大文字小文字無視、`%` のリテラル扱い、`_` のリテラル扱い、カテゴリとの AND、`from`/`to` との AND、非 ADMIN は inactive を含めず ADMIN は含める、`keyword` 未指定で全件（自分が入れたリソースが含まれること）、全角スペースのみで全件、前後に全角スペースを付けても一致、一致なしで 0 件、`totalElements` が絞り込み後の件数であること。件数の厳密な比較は、自分が入れた範囲に限る（制約 1）
- [x] **Step 11**: バックエンドをコンパイルしてテストを実行し、フォーマットを整える（`./gradlew spotlessApply`、`./gradlew test --tests "*ResourceServiceTest" --tests "*ResourceControllerTest"`）。失敗したら原因を直して再実行する。正式な検証は Build and Test で行う

### D. フロントエンド

- [x] **Step 12**: `frontend/src/server/actions/resources.ts` を更新する（`ListResourcesParams` に `keyword?: string`、`if (params?.keyword) queryParams.keyword = params.keyword;`）
- [x] **Step 13**: `frontend/src/app/(authenticated)/resources/page.tsx` を更新する（`SearchParams` に `keyword`、Server Action とフォームに渡す）
- [x] **Step 14**: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` を更新する（`defaultKeyword`、全幅の入力欄、`handleSubmit` で `trim()` して空でなければ `keyword` を付ける）。既存の不要コード（未使用の依存、無意味な `replace`）は整理しない（スコープ外）

### E. フロントエンドのテスト

- [x] **Step 15**: `frontend/tests/unit/server/actions/resources.test.ts` に、`keyword` を渡すとクエリに載るテストと、未指定と空文字ではクエリに載らないテストを足す（既存のテストは変更しない）
- [x] **Step 16**: `pnpm test resources`、`pnpm lint`、`pnpm format:check` を実行する。失敗したら直す

### F. ドキュメントと確認

- [x] **Step 17**: `Docs/spec/aidlc-docs/construction/resource-list-keyword-search/code/code-summary.md` を作る（変更したファイルと新規ファイルの区別、テストの一覧、設計との差異があればその理由）
- [x] **Step 18**: 重複ファイル（`*_modified*`、`*_new*`）がないこと、変更が計画の範囲に収まっていること（`git status`、`git diff --stat`）を確認する

## 見積もり

- **ステップ数**: 18
- **新規ファイル**: 2（`ResourceSpecifications.java`、`code-summary.md`）
- **変更ファイル**: 本番コード 6（`ResourceRepository`、`ResourceService`、`ResourceController`、`resources.ts`、`page.tsx`、`ResourceFilterForm.tsx`）、テスト 3（`ResourceServiceTest`、`ResourceControllerTest`、`resources.test.ts`）、仕様書 2（`api-spec.md`、`screen-spec.md`）

## 実装時の注意（設計から引き継ぐ）

- 正規化は BE が正。Java の `trim()` は全角スペースを除去しないため `strip()` を使う（NFR-07）
- エスケープ文字は `\`。`\` を最初に処理する
- 両辺を DB の `LOWER` で小文字化する
- `description` の NULL は OR の三値論理に任せ、`COALESCE` を使わない
- `from`/`to` の「片方のみ指定は 400」は変えない
