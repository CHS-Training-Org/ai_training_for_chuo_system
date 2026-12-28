# Code Generation Summary: resource-keyword-search

計画：`Docs/spec/aidlc-docs/construction/plans/resource-keyword-search-code-generation-plan.md`

## 変更したファイル（Modified）

### Backend
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`
  - JPQL の `@Query` を 2 本追加：`Page<Resource> searchByKeyword(category, activeOnly, pattern, pageable)`、`List<Resource> searchAllByKeyword(category, activeOnly, pattern)`
  - 共通条件は定数 `KEYWORD_WHERE`：`(:category IS NULL OR r.category = :category) AND (:activeOnly = false OR r.isActive = true) AND (lower(r.name) LIKE :pattern ESCAPE '!' OR lower(coalesce(r.description, '')) LIKE :pattern ESCAPE '!')`
  - 既存の派生クエリ 6 本は変更なし
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java`
  - `list` を `list(category, keyword, from, to, isAdmin, pageable)` に変更
  - `toLikePattern`（`strip()`、小文字化、エスケープ、前後に `%`。null・空白のみは null）と `escapeLike`（`!`、`%`、`_` の順）を追加（パッケージ内可視）
  - `listPaginated` と `fetchAllCandidates` に `pattern` を通し、null なら既存の経路、非 null なら新しい 2 本を使う。`listWithAvailabilityFilter` の占有除外と手動ページ分割は変更なし
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`
  - `@RequestParam(required = false) String keyword` を追加。バリデーションは追加していない

### Frontend
- `frontend/src/server/actions/resources.ts`：`keyword` を値があるときだけクエリに付ける
- `frontend/src/app/(authenticated)/resources/page.tsx`：`keyword` を Server Action とフォーム（`defaultKeyword`）に渡す
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`
  - `defaultKeyword`、`name="keyword"` の入力欄（ラベル「キーワード」、`defaultValue` による非制御入力、`data-testid="resource-filter-keyword-input"`）を追加
  - 既存の「カテゴリ・開始・終了」の 3 列のグリッドは変えず、別の行として置いた
  - 送信時に `keyword` を `trim()` し、空なら URL に付けない。リセットは既存の `router.push("/resources")` のまま
  - 既存の不備（`useCallback` の未使用依存、`replace("T", "T")`）は触っていない（R-3）

## 変更したテスト

- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`
  - 既存 4 か所の `list(...)` 呼び出しを 6 引数に書き換え（`keyword` に null を挿入しただけで、期待値は変更なし）
  - 追加：`ListWithKeyword`（6 件）、`KeywordPattern`（6 件）
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`：説明文あり・名称に `%` を含むシード 2 件とクリーンアップを追加。キーワード検索の結合テストを 14 件追加（名称一致、説明一致、大文字小文字、0 件、`%` と `_` の文字どおりの照合、カテゴリとの AND、MEMBER と ADMIN の inactive、空白のみ、期間との併用、`totalElements`）
- `frontend/tests/unit/server/actions/resources.test.ts`：`keyword` の転送と、未指定・空文字で付かないこと（2 件）
- `frontend/tests/unit/pagination-nav.test.ts`：ページ送りで `keyword` が保持されること（2 件）

## 作成したファイル（Created）

- `frontend/tests/unit/resources/ResourceFilterForm.test.tsx`（7 件）：初期値、送信時の `keyword` と trim、空・空白のみで付かないこと、日時との併用、リセット。`@testing-library/react`、`user-event`、`jest-dom`、`tests/unit/setup.ts` はすでにあったため、依存の追加も vitest 設定の変更もしていない
- `Docs/spec/aidlc-docs/construction/resource-keyword-search/code/summary.md`（このファイル）

## 実行した検証（Step 13）

- BE：`./gradlew test --tests "*ResourceServiceTest" --tests "*ResourceControllerTest"` が成功（H2）。`ResourceServiceTest` の 29 件（新規 12 件を含む）と `ResourceControllerTest` の 35 件が失敗 0
- FE：`pnpm test resources pagination-nav` が成功（3 ファイル、32 件）
- 全体のテスト、`spotlessCheck`、`checkstyleMain`、`pnpm lint`、`pnpm format:check` は Build and Test で実行する

## 実装中に判断したこと

- LIKE の `ESCAPE` はバックスラッシュを避けて `'!'`（Java 文字列と HQL リテラルの二重の解釈を避けるため）
- 前後の空白の除去は `String.strip()`。`trim()` と違って全角空白（U+3000）も除かれる。FE の `trim()`（JS）も全角空白を除くため、両者は一致する
- 小文字化は Java 側の `toLowerCase(Locale.ROOT)` と、DB 側の `lower()` の組み合わせ。日本語の名称には影響しない

## R-1 の確認手順（実行はユーザー）

H2 のテストでは、`(:category IS NULL OR ...)` の null の enum パラメータが PostgreSQL で型推論に失敗するかを検出できない。DevContainer の起動済みの PostgreSQL を使い、`docker compose up` は実行せずに、次の手順で確認する。

1. VS Code の Run and Debug で BE（`BookflowApplication`）を起動する。環境変数 `DB_URL` などは DevContainer の既定のまま使う
2. FE を起動し（`cd frontend && pnpm dev`）、サインイン画面の「開発専用ロール別ログインボタン」で MEMBER または ADMIN としてログインする
3. `/resources` で次を順に試し、結果の件数と表示を確認する
   - キーワードのみ（例：「会議室」）。このとき `category` は null で、PostgreSQL の型推論が問題になる最も重要なケース
   - キーワードとカテゴリの併用
   - キーワードと開始・終了日時の併用
   - 大文字小文字違い、`%` だけのキーワード
   - 空のまま「絞り込む」と「リセット」で、条件が解除されること
4. BE のコンソールのログに、`could not determine data type of parameter`、`operator does not exist`、`SQLGrammarException` などのエラーが出ていないことを確認する
5. 失敗した場合は、実装を変えずに、ログの該当部分と操作を AI に伝える。要件の C-1（省略可能な条件の JPQL 2 本）から外れる代替案になるため、方針を相談してから直す

## 未確認事項

- PostgreSQL 上での動作（R-1）は、ユーザーが Run and Debug で確認し、問題なし（2026-12-28 にユーザーが報告。AI は DB に接続していない）
- `docs-next` のビルドによるリンク確認（`docs` コンテナが再起動中だったため未実施。この課題ではリンクの追加なし）
