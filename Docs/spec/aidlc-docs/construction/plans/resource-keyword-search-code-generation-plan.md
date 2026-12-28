# Code Generation Plan: resource-keyword-search

この計画が Code Generation の唯一の真実の源である。生成は上から順に 1 ステップずつ実行し、完了したらその場でチェックを付ける。

## Unit Context

- **Unit**: resource-keyword-search（縦切り 1 本。Units Generation はスキップ済みのため単一ユニット）
- **入力**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-1〜FR-13、C-1〜C-3、NFR-1〜NFR-5、R-1〜R-3）、`Docs/spec/aidlc-docs/inception/plans/execution-plan.md`
- **仕様書**: 更新済み（`api-spec.md`、`screen-spec.md`、`requirements.md` の RES-09〜RES-12）。コードは仕様に合わせる
- **ストーリー**: User Stories はスキップ済み。追跡は要件 ID（FR-n）で行う
- **依存**: 他ユニットなし。DB スキーマ変更なし（Flyway マイグレーションなし）
- **サービス境界**: BE は 4 レイヤー（presentation → application → domain）。FE は Server Component → Server Action → BE
- **コード配置**: アプリケーションコードはワークスペース直下の `backend/` と `frontend/`。`Docs/spec/aidlc-docs/` には Markdown の要約だけを置く

## ユーザーが確定済みの設計判断

| 項目 | 決定 |
|------|------|
| Repository | `@Query` の JPQL を Page 版と List 版の 2 本だけ追加。`category` とロール別の有効条件は省略可能な条件。既存の派生クエリ 6 本は変更しない（C-1、C-2） |
| `ResourceService.list` の署名 | 6 引数 `list(category, keyword, from, to, isAdmin, pageable)` に変更し、既存テストの呼び出し 4 か所を書き換える |
| R-1 の確認 | ユーザーが VS Code の Run and Debug で行う。AI は起動済み DB に接続しない。`docker compose up` は実行しない |
| `ResourceFilterForm` の既存の不備 | 触らない（R-3） |
| 整形 | `spotlessApply` と `pnpm format` は使わない。確認は `spotlessCheck` と `format:check`、違反は Edit で直す |

## この計画での実装方針（要件を満たすための具体化）

- **エスケープ文字**: LIKE の `ESCAPE` は `'!'` を使う。バックスラッシュは Java 文字列と HQL リテラルの二重の解釈が絡んで誤りやすいため避ける。Service 側で `!`、`%`、`_` の順に `!` を前置してエスケープする（先に `!` 自身を処理する）
- **パターンの組み立て**: Service が `"%" + escape(trim(keyword).toLowerCase(Locale.ROOT)) + "%"` を作り、Repository には常に非 null の `pattern` を渡す。`keyword` が null または空白のみのときは新クエリを呼ばず、既存の経路をそのまま通す（FR-5、FR-9）。これにより `pattern` が null になる事故が起きない
- **JPQL の条件**: `(:category IS NULL OR r.category = :category) AND (:activeOnly = false OR r.isActive = true) AND (lower(r.name) LIKE :pattern ESCAPE '!' OR lower(coalesce(r.description, '')) LIKE :pattern ESCAPE '!')`。`description` が null でも `name` の一致で拾える（FR-10）
- **期間指定ありの経路**: 候補取得（`fetchAllCandidates`）で List 版を使い、後段の占有除外と手動ページ分割は変更しない（FR-12）
- **FE のトリム**: フォーム送信時に `keyword` を trim し、空なら URL に付けない（FR-5、FR-13）。ページ送りは `PaginationNav` が `query={params}` を引き継ぐため追加実装は不要

## 変更するファイル（Brownfield: すべて既存ファイルの編集。同名コピーは作らない）

| 層 | ファイル | 変更 |
|----|---------|------|
| BE | `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` | `@Query` 2 本の追加 |
| BE | `backend/src/main/java/com/example/bookflow/application/ResourceService.java` | `list` の署名変更、キーワードの正規化とエスケープ、候補取得の分岐 |
| BE | `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` | `keyword` の受け取り |
| BE テスト | `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` | 既存 4 か所の呼び出しを書き換え、キーワードのテストを追加 |
| BE テスト | `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` | 説明文つきのシードの追加と、H2 上の結合テスト |
| FE | `frontend/src/server/actions/resources.ts` | `keyword` パラメータの追加 |
| FE | `frontend/src/app/(authenticated)/resources/page.tsx` | `keyword` の受け渡し |
| FE | `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` | 入力欄の追加と URL 組み立て |
| FE テスト | `frontend/tests/unit/server/actions/resources.test.ts` | `keyword` の転送のテスト |
| FE テスト | `frontend/tests/unit/pagination-nav.test.ts` | `keyword` がページ送りで保持されるテスト |
| FE テスト | `frontend/tests/unit/resources/ResourceFilterForm.test.tsx`（新規） | 送信とリセットで組み立てる URL のテスト |
| 記録 | `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md`（新規） | 生成結果の要約（Markdown のみ） |

## 生成ステップ

### Repository Layer

- [x] **Step 1: Repository の JPQL を追加する**（FR-1、FR-2、FR-4、FR-11、C-1〜C-3）
  - `ResourceRepository` に `Page<Resource> searchByKeyword(category, activeOnly, pattern, Pageable)` と `List<Resource> searchAllByKeyword(category, activeOnly, pattern)` を追加する
  - Page 版は `countQuery` を明示する（`ReservationRepository` の `@Query` の先例と同じ書き方）
  - 既存の派生クエリ 6 本と Javadoc の既存記述は変更しない。クラス Javadoc に、キーワード検索用の 2 本が加わったことを 1 文で足す
- [x] **Step 2: Repository 層の要約**: 追加した 2 本のシグネチャと条件式を `summary.md` に書く（Step 12 でまとめて書いてもよい）

### Business Logic

- [x] **Step 3: Service を変更する**（FR-5〜FR-12、NFR-1）
  - `list` の署名を `list(category, keyword, from, to, isAdmin, pageable)` に変更する
  - `keyword` の正規化（null、空白のみは null）と LIKE パターン生成の純粋な静的メソッドを追加する（テストから直接呼べる可視性にする）
  - `listPaginated` と `fetchAllCandidates` に `pattern` を通し、`pattern` が null なら既存の呼び出しをそのまま使い、非 null なら新しい 2 本を呼ぶ。`listWithAvailabilityFilter` の占有除外と手動ページ分割は変更しない
  - Javadoc を `keyword` に合わせて更新する
- [x] **Step 4: Service のユニットテストを書く**（Mockito）（FR-5〜FR-12）
  - 既存 4 か所の `list(...)` 呼び出しを 6 引数に書き換える（`keyword` に null を挿入するだけ。期待値は変えない）
  - 新しい `@Nested` を追加し、命名は `method_condition_expected`（ADR-018）で次を検証する
    - 非 ADMIN とキーワードで、`searchByKeyword` が `activeOnly = true` とパターンつきで呼ばれる
    - ADMIN とキーワードで `activeOnly = false`、カテゴリ指定が引き継がれる
    - 前後の空白と大文字小文字が正規化される（例：`"  ProjeCTor "` → `"%projector%"`）
    - 空白のみのキーワードは新クエリを呼ばず、既存の派生クエリが呼ばれる（`verify(never())`）
    - `%`、`_`、`!` がエスケープされる
    - キーワードと `from`/`to` の併用で、List 版の候補から占有リソースが除外される
    - エスケープ処理の静的メソッド単体のテスト
- [x] **Step 5: Business Logic の要約**

### API Layer

- [x] **Step 6: Controller を変更する**（FR-1、NFR-1）
  - `list` に `@RequestParam(required = false) String keyword` を追加し、Service に渡す。クラス・メソッドの Javadoc に `keyword` を追記する
  - バリデーションエラーは追加しない（長さ上限なし、FR-8）。`from`/`to` の片方指定の検査は変更しない
- [x] **Step 7: API 層の結合テストを書く**（H2、`ResourceControllerTest`）（FR-1〜FR-4、FR-9〜FR-11）
  - シードに、`description` つきのリソース 1 件と `%` を含む名称のリソース 1 件を足し、`@AfterEach` で削除する
  - 検証：名称に一致、説明に一致（大文字小文字の違いを含む）、一致なしで空配列、`%` が文字どおりに照合される、カテゴリとの AND、MEMBER は inactive を `keyword` でも見られない、ADMIN は見られる、空白のみは全件、`from`/`to` との併用、`description` が null のリソースが名称の一致で返る、ページネーションの `totalElements` が正しい（`countQuery` の確認）
  - 結合テストで JPQL（`lower()` と `coalesce` と `ESCAPE`、TEXT 列）が H2 で動くことを確認する。動かない場合は、その場で止めて原因と代替案を報告する（要件の方式を黙って変えない）
- [x] **Step 8: API 層の要約**

### Frontend Components

- [x] **Step 9: Server Action と一覧ページを変更する**（FR-1、FR-13）
  - `resources.ts`：`ListResourcesParams` に `keyword?: string` を足し、値があるときだけクエリに付ける
  - `page.tsx`：`SearchParams` に `keyword` を足し、`listResourcesAction` と `ResourceFilterForm`（`defaultKeyword`）に渡す
- [x] **Step 10: `ResourceFilterForm` を変更する**（FR-3、FR-5、FR-13、R-3）
  - `defaultKeyword` の prop と、`name="keyword"` のテキスト入力（ラベル「キーワード」）を追加する。`defaultValue` による非制御入力で、日時欄と同じ作り
  - 送信時に `keyword` を trim し、空でなければ `URLSearchParams` に付ける。リセットは既存の `router.push("/resources")` のまま（URL から `keyword` が消える）
  - 既存の「カテゴリ・開始・終了」の 3 列のグリッド（`grid-cols-1 gap-4 sm:grid-cols-3`）は変えない。キーワード欄は、そのグリッドの外に別の行（独立した `div`）として追加する（承認時のユーザー条件。既存画面への影響を小さくするため）。`handleSubmit` の依存配列の `searchParams` と `defaultFrom?.replace("T", "T")` など既存の不備は触らない
  - 自動テスト向けに、新しい入力にだけ `data-testid="resource-filter-keyword-input"` を付ける（Code Generation の規約）
- [x] **Step 11: FE のユニットテストを書く**（Vitest）
  - `resources.test.ts`：MSW の `server.use` でリクエスト URL を捕まえ、`keyword` が転送されること、未指定では付かないことを確認する
  - `pagination-nav.test.ts`：`keyword` を含む `query` から作る `href` に `keyword` が残ることを確認する
  - `ResourceFilterForm.test.tsx`（新規）：`next/navigation` をモックし、キーワード入力と送信で `router.push` に `keyword` が付くこと、前後の空白が除かれること、空のときは付かないこと、リセットで `/resources` に遷移することを確認する。承認時のユーザー条件として、`@testing-library/react` など必要なライブラリと設定がすでにある場合だけ作成する（新しい依存の追加と vitest 設定の変更はしない）。必要な道具がない場合は作成せず、その旨を報告する（その部分は Build and Test の画面での確認で代える）。確認の結果、`@testing-library/react`、`user-event`、`jest-dom`、`tests/unit/setup.ts` はすでにあるため作成する。Radix の Select が jsdom で支障になる場合は、設定を変えずに、止めて相談する（テストを黙って省かない）
- [x] **Step 12: Frontend の要約**

### 検証と記録

- [x] **Step 13: コンパイルと対象テストの実行**（Build and Test の前段。破壊的な操作はしない）
  - BE：`./gradlew test --tests "*ResourceServiceTest"`、`--tests "*ResourceControllerTest"`
  - FE：`pnpm test resources`（`resources.test.ts` と `ResourceFilterForm.test.tsx`）、`pnpm test pagination-nav`
  - 全体の実行と lint、format の確認は Build and Test で行う
- [x] **Step 14: R-1 の確認手順を用意する**（実行はユーザー）
  - `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md` に、Run and Debug での BE 起動、ブラウザの開発専用ロール別ログインでの確認観点（キーワードのみ、カテゴリ併用、日時併用、大文字小文字、`%`）、見るべき BE ログ（`could not determine data type of parameter` などのエラー）を書く
  - PostgreSQL で型推論の失敗が出た場合は、実装を変えずに、ユーザーに報告して方針を相談する（要件の C-1 から外れる代替案のため）
- [x] **Step 15: 生成結果の要約を書く**：変更したファイルと作成したファイル、テストの一覧、未確認事項を `summary.md` にまとめる
- [x] **Step 16: 重複ファイルがないことを確認する**：`git status` で `_modified` などの同名コピーがないことを確認する

## 要件のトレーサビリティ

| 要件 | 担当ステップ |
|------|-------------|
| FR-1、FR-2 | 1、3、6、7 |
| FR-3 | 10、11 |
| FR-4、FR-11 | 1、3、7 |
| FR-5、FR-6、FR-7、FR-8 | 3、4、10、11 |
| FR-9、NFR-1 | 3、4、7 |
| FR-10 | 1、7 |
| FR-12 | 3、4、7 |
| FR-13 | 9、10、11 |
| C-1、C-2、C-3 | 1、3 |
| NFR-2 | 4、7、11 |
| NFR-4 | 全ステップ（Build and Test で spotlessCheck、checkstyle、lint、format:check を確認） |
| R-1 | 14（ユーザーが実行） |
| R-3 | 10 |

## 範囲外

- E2E テスト（`/resources` の既存 E2E がなく、今回の受入条件にも含まれない）
- `name`/`description` のインデックス追加、Flyway マイグレーション（NFR-3）
- 既存の派生クエリ 6 本の変更、`ResourceFilterForm` の既存の不備の修正
- ソート順の選択（別課題 `resource-list-sort`）
- コミットと push（`/commit-push` の役割。このワークフローでは行わない）

## 見積もり

- ステップ数：16（コード変更 8 ファイル、テスト 5 ファイル、うち新規 2 ファイル）
- 課題シートの推定工数 2〜3 時間の範囲
