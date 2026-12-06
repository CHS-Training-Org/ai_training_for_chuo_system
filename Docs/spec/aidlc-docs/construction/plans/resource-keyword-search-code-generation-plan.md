# Code Generation Plan: resource-keyword-search

この計画が Code Generation の唯一の正である。

## Unit Context

- **Unit**: resource-keyword-search（縦切り 1 ユニット。BE + FE + 仕様）
- **Requirements**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-1〜6、決定事項）
- **Stories**: なし（User Stories は SKIP）
- **Dependencies**: 既存の `GET /api/resources`、`ResourceFilterForm.tsx`。データモデル・Flyway の変更なし
- **Workspace Root**: /workspace（アプリケーションコードは `backend/` と `frontend/`）

## Design Decision（Specification と `@Query` の比較）

**採用: JPA Specification（`keyword` 指定時の新経路にだけ使う）**

| 観点 | Specification | `@Query`（JPQL） |
|------|---------------|------------------|
| 任意条件の組み合わせ | 条件を述語として足し引きでき、メソッドが増えない | null 許容の引数（`:p IS NULL OR ...`）で書く。PostgreSQL では型が決まらずエラーになりやすい |
| 空き確認（from/to）経路 | 同じ述語で `findAll(spec)`（全件）を使える | 全件版とページ版の 2 本が必要 |
| LIKE のエスケープ | 述語の中で `escape` 文字を指定できる | `ESCAPE` 句を JPQL に書く |

- `keyword` が未指定または空白のみのときは、既存のメソッド（`findByCategory...` 等）をそのまま使う。既存の `ResourceServiceTest`（Mockito でこれらをスタブ）を変えずに pass させるため。
- `keyword` があるときだけ、`category` / `isActive` / `keyword` の述語を AND で組み、`findAll(spec, pageable)` または `findAll(spec)` を使う。
- 検索語は `trim` → `%` `_` `\` をエスケープ → 小文字化し、`lower(name)` / `lower(description)` に `like ... escape '\'` で適用する（`description` が null なら不一致）。

## Steps

### Spec（完了済み）
- [x] Step 1: `api-spec.md` / `screen-spec.md` / `requirements.md`（RES-09）を `/update-spec` で更新し、`bash scripts/build-docs.sh` が成功した

### Backend（Repository → Service → Controller）
- [x] Step 2: `domain/ResourceRepository.java` に `JpaSpecificationExecutor<Resource>` を追加する
- [x] Step 3: `domain/ResourceSpecifications.java`（新規）に述語を実装する。`escapeLike(String)`、`keywordContains(String)`、`categoryEquals`、`activeOnly`
- [x] Step 4: `application/ResourceService.java` の `list` に `keyword` 引数を追加する。`listPaginated` と `fetchAllCandidates` で、`keyword` があれば Specification 経路に分岐する。trim と空白のみの判定はここで行う
- [x] Step 5: `presentation/ResourceController.java` の `list` に `@RequestParam(required = false) String keyword` を追加し、Javadoc を更新する
- [x] Step 6: `ResourceServiceTest` に追加する（keyword 未指定で既存経路・trim・空白のみは未指定・大文字小文字・`%` `_` のエスケープ・非 ADMIN で inactive 除外・from/to 併用）。既存テストは `list` のシグネチャ変更に合わせて引数を足すのみ
- [x] Step 7: `ResourceControllerTest` に追加する（`keyword` が Service へ渡る・未指定で従来どおり）。H2 を使うテストがあれば、実際の LIKE の挙動（大文字小文字、`%` `_`）を 1 本確認する
- [x] Step 8: BE の確認として `./gradlew spotlessApply`、`checkstyleMain`、`test` を実行する

### Frontend
- [x] Step 9: `server/actions/resources.ts` の `ListResourcesParams` に `keyword` を追加し、値があるときだけクエリに付与する
- [x] Step 10: `resources/page.tsx` の `SearchParams` に `keyword` を追加し、Action と `ResourceFilterForm` へ渡す。ページネーションの `query` には `params` 全体を渡しているため、`keyword` は保持される
- [x] Step 11: `resources/ResourceFilterForm.tsx` にキーワード入力欄（`Label` と `Input`、`name="keyword"`）を追加する。送信時に空でなければ `keyword` を付与する。「リセット」は既存どおり `/resources` へ戻す
- [x] Step 12: `tests/unit/server/actions/resources.test.ts`（と必要なら `msw/handlers.ts`）を更新する。keyword を渡したときにクエリへ付与される・未指定なら付かない
- [x] Step 13: FE の確認として `pnpm lint`、`pnpm format:check`、`pnpm test` を実行する

### Summary
- [x] Step 14: 変更ファイルの要約を `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md` に書く（Markdown のみ）

## Files（予定）

- Modified: `ResourceRepository.java`、`ResourceService.java`、`ResourceController.java`、`ResourceServiceTest.java`、`ResourceControllerTest.java`、`resources.ts`、`resources/page.tsx`、`ResourceFilterForm.tsx`、`resources.test.ts`
- Created: `ResourceSpecifications.java`、（任意）`ResourceSpecificationsTest.java`、`summary.md`
- 重複ファイル（`*_modified` 等）は作らない

## Scope

14 ステップ。うち実装は Step 2〜13。
