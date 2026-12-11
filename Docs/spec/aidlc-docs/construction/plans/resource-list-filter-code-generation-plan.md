# Code Generation Plan: resource-list-filter

この計画が Code Generation の唯一の実行手順である。Part 2 では、ここに書かれたステップだけを順に実行し、完了したステップのチェックボックスをその場で `[x]` にする。

## Unit Context

- **Unit**: resource-list-filter（縦切り 1 件。Units Generation はスキップ）
- **Stories**: User Stories はスキップ。トレーサビリティはビジネス要求シートの要件・受入条件と、`requirements.md`（aidlc）の項目に対応づける
- **Dependencies**: 他のユニットなし。仕様の更新（`requirements.md` RES-09、`api-spec.md`、`screen-spec.md`）は完了済み
- **Interface（契約）**: `GET /api/resources?keyword=<string>`（任意、後方互換）。`api-spec.md` の記述が正
- **DB**: エンティティ変更なし、Flyway 追加なし
- **Code location**: ワークスペース直下の `backend/`、`frontend/`（`Docs/spec/aidlc-docs/` にはコードを置かない）

## 設計方針（確認済みの決定事項）

- 検索ロジックは JPA Specification（ADR-012 に適合）。条件の組み立ては `domain` に置く（Repository と同じレイヤー。`presentation` には持ち込まない）
- 大文字小文字の非区別は `lower()` 比較（H2 では `ILIKE` が使えない）。`%` と `_` と `\` はエスケープし、`ESCAPE '\'` を指定する
- `keyword` は前後の空白を除去し、空なら条件なし。内部の空白は通常の文字
- `name` または `description` の部分一致。`description` が null でも `name` が一致すれば含む
- `ResourceRepository` が `JpaSpecificationExecutor<Resource>` を継承し、置き換えた派生クエリ 6 本（`findByIsActiveTrue` 2、`findByCategoryAndIsActiveTrue` 2、`findByCategory` 2）を削除する。他に利用箇所はない（確認済み。`ResourceService` と `ResourceServiceTest` のみ）
- `findByIdForUpdate`（悲観ロック）は変更しない
- ページネーションなし経路（`from` / `to` あり）と、あり経路の両方で同じ Specification を使う
- 並び順は既存のまま（変更しない。ソートは別課題）

## 注意点（Part 2 で確認すること）

- `Resource` の属性名は `isActive`（フィールド名）。Specification のパスは `root.get("isActive")`。起動時に誤っていれば実行時エラーになるため、テストで必ず通す
- Mockito の `ResourceServiceTest` は Specification の中身を検証できない。実データでの絞り込みは H2 を使う `ResourceControllerTest` で検証する
- H2 と PostgreSQL の差は `lower()` と `ESCAPE` で吸収する。PostgreSQL での実機確認は Build and Test の手順に含める（ローカルの PostgreSQL で手動確認）
- 既存テストが `ResourceService.list(...)` を呼ぶ引数に `keyword` を足すため、呼び出し 4 箇所を更新する

## Steps

### バックエンド（先に実施。API の契約を固める）

- [x] **Step 1: Specification を作る**（Business Logic Generation）
  - 新規 `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`
  - `static Specification<Resource> active()`（`isActive = true`）、`byCategory(ResourceCategory)`（null なら条件なし）、`keywordContains(String)`（null・空白のみなら条件なし。`name` と `description` の `lower()` に対する `like ... escape '\'` の OR）
  - `static String normalizeKeyword(String)`（trim、空なら null）と `static String escapeLike(String)`（`\`、`%`、`_` をエスケープ）を、単体テストできる形で公開する
  - Javadoc は日本語で、既存のスタイルに合わせる
- [x] **Step 2: Specification の単体テスト**（Business Logic Unit Testing）
  - 新規 `backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java`
  - `normalizeKeyword`：前後の空白除去、空白のみ・空文字・null が null、内部の空白は保持
  - `escapeLike`：`%`、`_`、`\` のエスケープ、変更不要な文字列はそのまま、日本語はそのまま
  - テスト名は `methodName_condition_expectedBehavior`（ADR-018）
- [x] **Step 3: Repository を Specification 対応にする**（Repository Layer Generation）
  - 変更 `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`：`JpaSpecificationExecutor<Resource>` を継承に追加。置き換えた派生クエリ 6 本を削除。クラスの Javadoc（ページ有無の 2 形式を持つ理由の記述）を現状に合わせて直す
- [x] **Step 4: Service に `keyword` を通す**（Business Logic Generation）
  - 変更 `backend/src/main/java/com/example/bookflow/application/ResourceService.java`
  - `list(category, keyword, from, to, isAdmin, pageable)` にシグネチャ変更。Specification（`byCategory` と `keywordContains`、非 ADMIN なら `active`）を 1 回組み立て、ページネーション経路は `findAll(spec, pageable)`、`from` / `to` 経路は `findAll(spec)` で候補を取得する
  - `listPaginated` と `fetchAllCandidates` を、Specification を受け取る形に整理する（重複する分岐の削除）。空き判定（`overlaps`、手動ページネーション）は変更しない
- [x] **Step 5: Controller に `keyword` を追加する**（API Layer Generation）
  - 変更 `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`：`@RequestParam(required = false) String keyword` を追加し、Service に渡す。Javadoc の `@param` を追記。`from` / `to` の同時指定の検証は変更しない
- [x] **Step 6: Service のユニットテストを更新・追加する**（Business Logic Unit Testing）
  - 変更 `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`
  - 既存の `list_*` 4 本のモックを、`findAll(any(Specification.class), eq(pageable))` と `findAll(any(Specification.class))` に置き換え、呼び出しに `keyword`（null）を追加する。検証内容（ロール別、占有除外、隣接は含む）は変えない
  - 追加：`keyword` を指定してもページネーション経路で `findAll(spec, pageable)` が呼ばれる、`from` / `to` との同時指定でも `findAll(spec)` 経路で占有除外が効く
- [x] **Step 7: Controller の結合テストを追加する**（API Layer Unit Testing、H2 の実データ）
  - 変更 `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`
  - テスト内で説明付きのリソースを追加して検証し、`@AfterEach` で確実に削除する（既存のシードデータ削除の方針に合わせる）
  - ケース：`name` の一致、`description` の一致、大文字小文字の非区別（英字）、`description` が null で `name` が一致、`%` を含むキーワードが文字どおりに検索される（`%` はワイルドカードとして全件に一致しない）、`_` も同様、前後の空白は除去される、空白のみは全件、`category` との AND、`from` / `to` との AND（占有されたリソースが出ない）、MEMBER に inactive が出ない、ADMIN は inactive も検索対象、`keyword` 未指定は従来と同じ件数
- [x] **Step 8: バックエンドを検証する**（Repository Layer Summary）
  - `cd backend` で `./gradlew spotlessApply` → `./gradlew checkstyleMain` → `./gradlew test`（まず `--tests "*ResourceSpecificationsTest" --tests "*ResourceServiceTest" --tests "*ResourceControllerTest"`、最後に全テスト）
  - 失敗した場合は原因を直してから次に進む。整形による差分があれば確認する

### フロントエンド（バックエンドの契約が固まってから）

- [x] **Step 9: Server Action に `keyword` を通す**（Frontend Components Generation）
  - 変更 `frontend/src/server/actions/resources.ts`：`ListResourcesParams` に `keyword?: string` を追加し、空でなければ `queryParams.keyword` に設定する。Server Action の Javadoc 相当のコメントを追記
- [x] **Step 10: 一覧ページに `keyword` を受け渡す**（Frontend Components Generation）
  - 変更 `frontend/src/app/(authenticated)/resources/page.tsx`：`SearchParams` に `keyword` を追加し、`listResourcesAction` と `ResourceFilterForm`（`defaultKeyword`）に渡す。`PaginationNav` の `query` は `params` をそのまま渡しているため、ページ送りで `keyword` が保たれる（確認のみ）
- [x] **Step 11: フィルタフォームにキーワード入力欄を追加する**（Frontend Components Generation）
  - 変更 `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`：`defaultKeyword` を受け取り、`Label` 付きの `Input`（`name="keyword"`、`type="text"`、`data-testid="resource-filter-keyword-input"`、`maxLength` は付けない）を追加する。送信時は `keyword` を trim し、空でなければ `params.set("keyword", ...)`。リセットボタンの挙動は変更しない（`/resources` へ遷移するため `keyword` も消える）
  - グリッドを 4 項目に合わせて調整する（例：`sm:grid-cols-2 lg:grid-cols-4`）。既存のコードのパターンに合わせ、スタイルは Tailwind のクラスだけで書く
  - 本課題の範囲外の既存コード（`searchParams` の未使用依存、`replace("T", "T")`）は変更しない
- [x] **Step 12: フロントエンドのテストを追加する**（Frontend Components Unit Testing）
  - 変更 `frontend/tests/unit/server/actions/resources.test.ts`：MSW のハンドラーでリクエスト URL を捕捉し、`keyword` が付くこと、未指定・空文字では付かないことを検証する
  - 新規（Vitest の設定で jsdom を使える場合）`frontend/tests/unit/` 配下の `ResourceFilterForm` のテスト：`next/navigation` をモックし、キーワード入力後の送信で `router.push` に `keyword` が含まれること、空のときは含まれないこと、`defaultKeyword` が入力欄に復元されることを検証する。jsdom の設定がコンポーネントテストに向かない場合は、このテストは作らず、理由を Step 14 のサマリーに書く
- [x] **Step 13: フロントエンドを検証する**（Frontend Components Summary）
  - `cd frontend` で `pnpm format` → `pnpm lint` → `pnpm test`（まず変更したテストファイル、最後に全体）。`pnpm build` で型エラーがないことも確認する

### ドキュメント

- [x] **Step 14: 実装サマリーを書く**（Documentation Generation）
  - 新規 `Docs/spec/aidlc-docs/construction/resource-list-filter/code/summary.md`：変更・追加したファイル（Modified と Created を分ける）、削除した派生クエリ、テストの一覧、受入条件との対応、検証コマンドの結果、既知の制約（PostgreSQL での実機確認の有無など）
  - 仕様書（`docs-next/docs/spec/`）は更新済みのため、実装中に仕様との差が出た場合のみ、仕様を先に直す

## 実装しないこと（範囲外）

- ソート順の選択（別課題 `resource-list-sort`）
- 全文検索、空白区切りの AND 検索、あいまい検索
- E2E テスト（Playwright）の追加。必要なら別途
- DB インデックスの追加（`lower()` の関数インデックスは今回の規模では不要。件数が増えた場合の課題として PR のメモに残す）
- `coding-conventions.md` の変更（運営者管理のため。PR の任意メモで運営者に伝える）

## 要件とのトレーサビリティ

| 受入条件・要件 | 対応するステップ |
|---|---|
| キーワードで名前または説明を含む結果のみ表示される | 1, 3, 4, 5, 7, 9, 10, 11 |
| 空にして「絞り込む」で条件が解除される | 11, 12（空のとき URL に付かない） |
| カテゴリ・期間・キーワードの AND | 4, 6, 7 |
| `keyword` 未指定時は既存と同じ | 4, 6, 7 |
| 既存のバックエンドテストが pass | 6, 8 |
| 検索ロジックのユニットテストをバックエンドに追加 | 2, 6, 7 |
| 大文字小文字の非区別、`%` と `_` の文字どおりの検索、空白の除去 | 1, 2, 7 |

## 規模

- ステップ数: 14（バックエンド 8、フロントエンド 5、ドキュメント 1）
- 変更するファイル: 既存 8（`ResourceRepository`、`ResourceService`、`ResourceController`、`ResourceServiceTest`、`ResourceControllerTest`、`resources.ts`、`page.tsx`、`ResourceFilterForm.tsx`）に加えてテスト 1（`resources.test.ts`）
- 新規ファイル: 3〜4（`ResourceSpecifications`、そのテスト、フォームのテスト（条件付き）、サマリー）
