# Code Generation Plan - keyword-search（単一ユニット）

> この計画が Code Generation の唯一の真実の源。生成中は各ステップ完了時に `[x]` に更新する。

## Unit Context
- **要件**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-01〜FR-06、FR-03a、スコープ外）
- **ストーリー**: なし（User Stories は SKIP）。要件 ID で追跡する
- **依存**: 既存の `GET /api/resources`、`ResourceFilterForm`。DB マイグレーション不要
- **既存ファイル**: `Docs/spec/aidlc-docs/inception/reverse-engineering/code-structure.md` の一覧に従い、すべてその場で修正する（コピーは作らない）

## 設計メモ（要件の判断を実装に落とす）
- 正規化: `keyword` を Unicode 空白（半角・全角 U+3000 を含む）で前後除去。結果が空なら null（未指定）。`String.strip()` は U+3000 も除去する（`trim()` は不可）
- 検索: `lower(name) LIKE :pattern ESCAPE '\'` OR `lower(description) LIKE :pattern ESCAPE '\'`。`description` が null の行は OR の片側が偽になるだけでエラーにならない
- エスケープ順序: `\` → `%` → `_`
- Specification は category / isActive / keyword を AND で合成する。ADMIN は isActive 条件を付けない
- 不要になる派生クエリ（`findByCategory*` / `findByIsActiveTrue*`）は、他から使われていなければ削除する。使用箇所は実装前に grep で確認する

## Steps

### A. Spec-first
- [x] Step 1: `/update-spec` で `docs-next/docs/spec/api-spec.md` §`GET /api/resources` に `keyword`（任意・部分一致・大文字小文字無視・前後の空白除去・空は未指定）を追記。`screen-spec.md` §`/resources` にキーワード入力欄と URL 反映を追記。frontmatter の日付と、課題シートの `references` 整合を確認する（FR-01〜04）

### B. Repository / Business Logic（BE）
- [x] Step 2: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java` を新規作成（`hasCategory` / `isActive` / `keywordMatches`、エスケープと正規化を含む）（FR-01, FR-02, FR-04, FR-06）
- [x] Step 3: `ResourceRepository` を `JpaSpecificationExecutor<Resource>` も継承するよう修正（使われなくなった派生クエリの整理を含む）
- [x] Step 4: `ResourceService` の `list` / `listPaginated` / `fetchAllCandidates` に `keyword` を通し、Specification で検索する。`from`/`to` の Java 側空き判定は変更しない（FR-01, FR-04, FR-05, FR-06）

### C. API Layer（BE）
- [x] Step 5: `ResourceController.list` に `@RequestParam(required = false) String keyword` を追加し、Javadoc を更新。`from`/`to` の既存検証は変更しない（スコープ外）

### D. BE テスト
- [x] Step 6: `backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java` を新規作成する。Mockito では Specification の絞り込みを検証できないため、`ResourceSpecifications` を実際の DB（H2）に対して検証する Repository 層のテストとする。構成は既存の `ResourceControllerTest`（`BaseControllerTest`）と同じ `@SpringBootTest` + `@ActiveProfiles("test")`（MockMvc は使わないので `BaseControllerTest` は継承せず、同じアノテーションを直接付ける）。`ResourceRepository` を `@Autowired` し、`JdbcTemplate` でシードデータを投入、`@AfterEach` で投入した行を削除する（共有される H2 コンテキストで他のテストと干渉しないよう、固定 UUID と検索語を本テスト専用にする）。ケース（FR-01〜06）:
  - 名称一致 / 説明文一致
  - 大文字・小文字を区別しない（FR-02）
  - `description` が null のリソースがあってもエラーにならない
  - カテゴリとの AND（FR-04）
  - `%` と `_` がリテラルとして検索される（`%` や `_` を含む名称の行と含まない行で区別できる）
  - 半角スペースのみ・全角スペースのみは未指定扱い（全件が返る）
  - ADMIN 相当（`isActive` 条件なし）は inactive を含み、一般ユーザー相当（`isActive = true`）は active のみ（FR-06）
  - keyword 未指定は従来と同じ件数（FR-05）
- [x] Step 7: `ResourceControllerTest`（`GET /api/resources?keyword=`、H2 結合）に、`keyword` 指定でレスポンスが絞り込まれること、`keyword` 未指定で従来どおり全件が返ること、ADMIN と MEMBER で inactive の出し分けが保たれることを追加（Service はモックせず、API 経由で検証する）
- [x] Step 8: 既存の `ResourceServiceTest` 等が引き続き通るよう、モックのシグネチャを新しい `list` に合わせて修正

### E. Frontend
- [x] Step 9: `frontend/src/server/actions/resources.ts` の `ListResourcesParams` と `queryParams` に `keyword` を追加
- [x] Step 10: `frontend/src/app/(authenticated)/resources/page.tsx` の `SearchParams` に `keyword` を追加し、Action と `ResourceFilterForm`（`defaultKeyword`）に渡す（FR-03a）
- [x] Step 11: `ResourceFilterForm.tsx` にキーワード入力欄を追加（`name="keyword"`、`data-testid="resource-filter-keyword-input"`、`defaultValue`＝`defaultKeyword`）。送信時は前後の空白を除去してから、空でなければ `keyword` を URL に付ける。レイアウトは 4 カラムに調整（FR-03, FR-03a）
- [x] Step 12: `frontend/tests/unit/server/actions/resources.test.ts` に keyword 付きの Action テストを追加（MSW で `keyword` クエリを検証）

### F. 検証と記録
- [x] Step 13: BE: `./gradlew spotlessApply checkstyleMain test`。FE: `pnpm lint` / `pnpm format` / `pnpm format:check` / `pnpm test`。失敗したら原因を直す
- [x] Step 14: コード生成サマリーを `Docs/spec/aidlc-docs/construction/keyword-search/code/summary.md` に作成（変更ファイル一覧・要件トレーサビリティ・重複ファイルがないことの確認）

### G. コミット（実装完了・承認後。`/commit-push` で分割案・ブランチ・push 有無を確認してから実行）
- [x] Step 15: 次の 3 コミットに分け、仕様書を先頭にする（Conventional Commits）。
  1. `docs(spec): ...` — `docs-next/docs/spec/api-spec.md`、`screen-spec.md`（Step 1）
  2. `feat(backend): ...` — BE 本体とテスト（Step 2〜8）
  3. `feat(frontend): ...` — FE 本体とテスト（Step 9〜12）
  - AI-DLC の記録（`Docs/spec/aidlc-state.md` / `aidlc-audit.md` / `aidlc-docs/`）はこの 3 つのどれにも含まれない。扱い（別コミットにするか、含めないか）は `/commit-push` の確認時にユーザーが決める

## 要件トレーサビリティ
| 要件 | ステップ |
|---|---|
| FR-01 | 1, 2, 4, 5, 6, 7 |
| FR-02 | 2, 6 |
| FR-03 / FR-03a | 1, 9, 10, 11, 12 |
| FR-04 | 2, 4, 6 |
| FR-05 | 4, 6, 7 |
| FR-06 | 2, 4, 6 |
| 空白（全角含む） | 2, 6, 11 |

## 規模
全 15 ステップ。変更は BE 5 ファイル（新規 1）、BE テスト 3（新規 1：`ResourceSpecificationsTest`）、FE 3、FE テスト 1、spec 2。
