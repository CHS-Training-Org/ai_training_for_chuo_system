# Code Generation Plan: resource-list-filter

この計画が Code Generation の唯一の真実の源である。生成中は、ここに書かれたステップだけを順に実行し、完了したステップのチェックボックスを即座に [x] にする。

## Unit Context

- **ユニット**: resource-list-filter（縦切り 1 本。Units Generation は SKIP のため単一ユニット）
- **対象シート**: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`
- **要件**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-01 から FR-14、NFR-01 から NFR-06）
- **ユーザーストーリー**: なし（User Stories は SKIP）。受入条件 6 項目が追跡の単位
- **依存**: 既存の `GET /api/resources`、`ResourceFilterForm.tsx`。DB スキーマ変更なし（マイグレーション不要）
- **コードの置き場所**: ワークスペースルート（`backend/`、`frontend/`、`docs-next/`）。`Docs/spec/aidlc-docs/` にはコードを置かない

## 設計上の決定（計画時点）

- **Specification の置き場所**: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`（新規）。`Resource` エンティティが既に JPA のアノテーションを持つため、`ResourceRepository` と同じ `domain` に置く。
- **条件の組み立て**: 管理者かどうか（`isActive`）、category、`keyword` を条件ごとの `Specification` にして AND で合成する。`ResourceRepository` は `JpaSpecificationExecutor<Resource>` を追加で継承する。
- **大文字小文字の無視（FR-02）**: `lower(name) like lower(:pattern) escape '\'` の形で組み立てる。DB の方言（PostgreSQL と H2）に依存する `ILIKE` は使わない。
- **エスケープ（FR-05）**: `\`、`%`、`_` の順にエスケープして前後を `%` で挟む。エスケープ文字は `\` とし、`escape` 句で明示する。
- **`description` が NULL（FR-07）**: `name` の条件と `description` の条件を OR で結ぶ。NULL の `description` の条件は偽として評価されるだけで、`name` が一致すれば残る。
- **空白の除去と上限（FR-03、FR-06）**: `ResourceController` で前後の空白を除去し、空なら `null` にする。除去後の長さが 100 を超えたら `ValidationException`（既存の `from`/`to` の検証と同じ流儀）。`ResourceService` と `Specification` は、空の `keyword` を条件なしとして扱う防御を持つ。
- **既存 API の互換**: `ResourceService.list` の引数に `keyword` を加える。`listPaginated` と `fetchAllCandidates` の 4 分岐は `Specification` に置き換え、`from`/`to` の重複判定とページネーション（FR-11）は既存のまま使う。
- **既存の派生クエリ**: `findByIsActiveTrue`、`findByCategory` 系は、他に使われているか確認し、使われていなければ削除する（未使用の残置を避ける）。

## リスクと留意点

- `ResourceServiceTest` は Mockito で `ResourceRepository` をモックし、`findByIsActiveTrue(pageable)` などの派生クエリをスタブしている。`Specification` に置き換えると、スタブ対象のメソッドが変わるため、既存テストのスタブを `findAll(Specification, Pageable)` に直す必要がある。テストの意図（ロール別の一覧、カテゴリ、`from`/`to`）は変えず、スタブの対象だけ直す。
- モックでは、`keyword` の一致そのもの（大文字小文字、エスケープ、NULL の `description`）を検証できない。そのため、実際の DB（H2）に対するリポジトリ層のテストを追加する。H2 での `lower()` と `escape` の挙動、`TEXT` カラム（CLOB）への `lower()` の可否は、このテストで確認する。
- Spring Boot 4.0（Spring Data JPA 4 系）では、`Specification` の API が従来と異なる可能性がある。実装時に、使用しているバージョンの API を確認してから書く。
- PostgreSQL での挙動は、ローカルでは H2 でしか検証できない。`lower()` と `like ... escape` は標準 SQL なので、両方で同じように動く想定とする。

## 実装ステップ

### Part A: 仕様（Spec-first）

- [x] **Step 1**: `/update-spec` で `docs-next/docs/spec/` を更新する（実装より先に行う）
  - `api-spec.md` §`GET /api/resources`：`keyword` クエリパラメータ（任意、100 文字以内、前後の空白は除去、名前と説明への大文字小文字を無視した部分一致、`%` と `_` はリテラル、AND 条件）と、100 文字超で 400 `VALIDATION_ERROR` を返すこと
  - `screen-spec.md` §`/resources`：フィルタフォームにキーワード入力欄（`maxLength` 100）を追記。「絞り込む」で 1 ページ目に戻ること
  - `requirements.md`：UC-02 に該当する要件があれば追記する（なければ変更しない）
  - 受入条件: FR-01 から FR-06、FR-12、FR-13 の記述が仕様書に反映される

### Part B: バックエンド

- [x] **Step 2**: `ResourceSpecifications` の作成（`backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`、新規）
  - `activeOnly()`、`hasCategory(ResourceCategory)`、`matchesKeyword(String)` の 3 つ。`null` と空の引数は「条件なし」を返す
  - `matchesKeyword` のエスケープ処理（`\`、`%`、`_`）と `escape` 句
- [x] **Step 3**: `ResourceRepository` の更新（`backend/.../domain/ResourceRepository.java`、変更）
  - `JpaSpecificationExecutor<Resource>` を継承に追加する
  - 他から参照されない派生クエリを削除する（参照を確認してから）
- [x] **Step 4**: `ResourceService` の更新（`backend/.../application/ResourceService.java`、変更）
  - `list(...)` に `keyword` を追加する
  - `listPaginated` と `fetchAllCandidates` を `Specification` の合成に置き換える（4 分岐の削除）
  - `from`/`to` の経路（`listWithAvailabilityFilter`）は、候補の取得を `Specification` に変えるだけで、重複判定とページネーションは変えない（FR-11）
- [x] **Step 5**: `ResourceController` の更新（`backend/.../presentation/ResourceController.java`、変更）
  - `@RequestParam(required = false) String keyword` を追加する
  - 前後の空白を除去し、空なら `null` にする。100 文字超なら `ValidationException`
  - Javadoc の説明を更新する
- [x] **Step 6**: リポジトリ層のテストの追加（`backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java`、新規）
  - H2 に対して `Specification` を実行する（`@DataJpaTest` または既存の方式に合わせる）
  - 検証: 名前一致、説明一致、大文字小文字の無視、NULL の `description`、`%` と `_` のリテラル扱い、`\` を含むキーワード、category との AND、非管理者での inactive の除外
- [x] **Step 7**: `ResourceServiceTest` の更新（`backend/src/test/.../application/ResourceServiceTest.java`、変更）
  - 既存のスタブを `findAll(Specification, Pageable)` と `findAll(Specification)` に直す。テストの意図は変えない
  - `keyword` が `Specification` の合成に渡ること、`from`/`to` の経路で候補取得後に重複判定とページネーションが従来どおり動くことを追加で検証する
- [x] **Step 8**: `ResourceControllerTest` の更新（`backend/src/test/.../presentation/ResourceControllerTest.java`、変更）
  - `keyword` 付きの一覧が 200 になる、前後の空白が除去される、空白のみは `keyword` なしと同じになる、101 文字で 400 `VALIDATION_ERROR` になる、100 文字は通る
- [x] **Step 9**: バックエンドの中間検証（`cd backend && ./gradlew spotlessApply test`、`./gradlew checkstyleMain`）
  - 既存テストを含め pass すること

### Part C: フロントエンド

- [x] **Step 10**: `listResourcesAction` の更新（`frontend/src/server/actions/resources.ts`、変更）
  - `ListResourcesParams` に `keyword?: string` を追加し、空でなければ `queryParams.keyword` に渡す
- [x] **Step 11**: `ResourceFilterForm.tsx` の更新（`frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`、変更）
  - `defaultKeyword` の props、キーワード入力欄（`maxLength={100}`、`data-testid="resource-filter-form-keyword-input"`）
  - 送信時に前後の空白を除去し、空でなければ `keyword` を URL に付ける。`page` は付けない（1 ページ目に戻る、FR-13）
  - 既存のグリッド（3 列）に、入力欄を収める
- [x] **Step 12**: `page.tsx` の更新（`frontend/src/app/(authenticated)/resources/page.tsx`、変更）
  - `SearchParams` に `keyword?: string` を追加し、`listResourcesAction` と `ResourceFilterForm` に渡す。ページネーションは `query` で `keyword` を引き継ぐ既存の仕組みを使う
- [x] **Step 13**: フロントエンドのテストの追加と更新
  - `frontend/tests/unit/server/actions/resources.test.ts`（変更）：`keyword` がクエリに載る、空のときは載らない
  - `frontend/tests/unit/resources/ResourceFilterForm.test.tsx`（新規）：入力した `keyword` が URL に付く、空のときは付かない、前後の空白が除去される、`page` が付かない、`maxLength` が 100
  - 必要なら `frontend/tests/unit/msw/handlers.ts` を変更する（現状のハンドラが `keyword` を無視して固定のレスポンスを返すだけなら、変更不要）
- [x] **Step 14**: フロントエンドの中間検証（`cd frontend && pnpm lint && pnpm format:check && pnpm test`）

### Part D: まとめ

- [x] **Step 15**: 変更の要約の作成（`Docs/spec/aidlc-docs/construction/resource-list-filter/code/summary.md`、新規、Markdown のみ）
  - 変更したファイルと新規ファイルの一覧、受入条件 6 項目との対応、残った留意点

## 受入条件との対応

| 受入条件 | 対応するステップ |
|---|---|
| キーワードで絞り込むと、名前または説明に含む結果のみが表示される | Step 2、4、6、11、12 |
| キーワードを空にして「絞り込む」を押すと、条件が解除される | Step 5、11、13 |
| カテゴリ・期間フィルタと同時に指定できる（AND） | Step 2、4、6、7 |
| `keyword` 未指定時の動作は既存と変わらない | Step 4、7、8 |
| 既存テストが引き続き pass する | Step 7、8、9（スタブの対象を直すが、テストの意図は変えない） |
| 検索ロジックのユニットテストをバックエンドに追加する | Step 6、7、8 |

## 見積もり

- **ステップ数**: 15（仕様 1、バックエンド 8、フロントエンド 5、まとめ 1）
- **変更するファイル**: 約 12。新規 4（`ResourceSpecifications`、`ResourceSpecificationsTest`、`ResourceFilterForm.test.tsx`、`summary.md`）
- **範囲外**: Playwright の結合テスト、複数語の分割検索、ソート順の選択
