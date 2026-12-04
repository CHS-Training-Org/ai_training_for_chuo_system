# Code Generation Plan: resource-list-filter

> この計画が Code Generation の唯一の真実の源である。Part 2 では、この計画の順序どおりに実行し、完了した手順は直ちに `[x]` にする。

## Unit Context

- **Unit**: resource-list-filter（単一ユニット。backend と frontend の縦切り）
- **Branch**: `feature/CHS-SHIMMURA-NAOKI/23-resource-list-filter-aidlc`
- **Workspace Root**: `/workspace`（アプリケーションコードは `backend/`、`frontend/`。`Docs/spec/aidlc-docs/` には置かない）
- **Requirements**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md`（FR-01〜FR-11）
- **仕様書**: 更新済み（`docs-next/docs/spec/api-spec.md`、`screen-spec.md`）。実装は仕様書に合わせる
- **Dependencies**: なし。DB スキーマ変更なし。新しいライブラリなし（Spring Data JPA の `JpaSpecificationExecutor` は既存依存に含まれる）
- **Interfaces / Contracts**: `GET /api/resources` に任意の `keyword`（string）を追加。レスポンスの形は不変
- **Database entities owned**: なし（`resources` を読むだけ）

## 設計上の判断（承認時に確認してほしい点）

- **D1：`keyword` なしの経路は変えない。** `keyword` が空または未指定のとき、既存の派生クエリ（`findByIsActiveTrue(pageable)` など）をそのまま使う。`keyword` があるときだけ Specification を使う。理由：受入条件「未指定時の動作は既存と変わらない」「既存テストが pass する」を、既存テストを書き換えずに守れる。欠点：一覧の取得経路が、派生クエリと Specification の 2 系統になる。
  - 代替案：すべての経路を Specification に統一する。経路は 1 系統になるが、既存の `ResourceServiceTest` のスタブ 3 か所（`findByIsActiveTrue(pageable)`、`findAll(pageable)`、`findByIsActiveTrue()`）を書き換える必要がある。
- **D2：`ResourceService.list` の 5 引数のメソッドを残す。** `keyword` 付きの新しいオーバーロードを追加し、5 引数のメソッドは `keyword = null` で新しい方に委譲する。理由：既存テストの呼び出し箇所を変えずにコンパイルできる。欠点：本番コードから呼ばれないメソッドが残る（Controller は新しい方を呼ぶ）。
  - 代替案：5 引数のメソッドを置き換え、既存テストの呼び出しに `null` を足す。
- **D3：フロントエンドのフォームを、URL の変化で作り直す。** `page.tsx` で `ResourceFilterForm` に `key`（`category`、`from`、`to`、`keyword` を連結した値）を渡す。理由：入力欄は非制御（`defaultValue`）なので、「リセット」で URL から `keyword` が消えても、入力欄の文字が残るおそれがある。作り直せば、入力欄が常に URL と一致する。
  - 影響：既存の `from`/`to`/`category` の入力欄にも同じ効果が及ぶ（リセット時に表示が URL に一致する）。
- **D4：フロントエンドのテストは、Server Action に 1 件だけ追加する。** `keyword` が API に中継されること（と、未指定なら付かないこと）。受入条件にはないが、変更が小さく、既存のテスト基盤（MSW）で書ける。フォームのコンポーネントテストは、既存に基盤がないため追加しない。

## 受入条件との対応

| 受入条件 | 実装する手順 | 検証するテスト |
|---|---|---|
| キーワードで名前または説明に一致する結果のみ | Step 1〜4 | Step 5（Controller、Service） |
| 空欄で「絞り込む」を押すと解除される | Step 8 | Step 5（空白は全件）、Build and Test で画面確認 |
| カテゴリ・期間と AND | Step 3 | Step 5（category、from/to との組み合わせ） |
| `keyword` 未指定時は既存と同じ | Step 3（D1） | 既存テストが無修正で pass |
| 既存のバックエンドテストが pass | Step 3（D1、D2） | Build and Test |
| 検索ロジックのユニットテストを追加 | Step 5 | Step 5 |

## Generation Steps

### Backend

- [x] **Step 1：Repository を Specification に対応させる**
  - 変更：`backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`
  - `JpaSpecificationExecutor<Resource>` を `extends` に追加する。既存のメソッドは変えない
  - 対応：FR-02、FR-06
- [x] **Step 2：検索条件の組み立て部品を作る**
  - 新規：`backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`
  - `name` または `description` の部分一致（小文字化して比較。`%` `_` とエスケープ文字を `\` でエスケープし、`LIKE ... ESCAPE '\'`）、`category`、`is_active = true` の各条件を返すメソッド。`description` が null でも `name` の一致で対象になること
  - `keyword` を DB に渡すときはパラメータとして渡し、文字列連結しない
  - Javadoc を既存の書き方に合わせる（Checkstyle 対象）
  - 対応：FR-02、FR-03、FR-05
- [x] **Step 3：Service に `keyword` を通す**
  - 変更：`backend/src/main/java/com/example/bookflow/application/ResourceService.java`
  - `keyword` 付きの `list` を追加（D2）。5 引数の `list` は `keyword = null` で委譲する
  - `keyword` の前後の空白を除去し、空なら null として扱う
  - `keyword` が null：既存の経路をそのまま使う（D1）
  - `keyword` あり：ページング経路は `findAll(spec, pageable)`、期間指定の経路は候補の取得を `findAll(spec)` にし、占有の除外と手動ページ分割は既存のまま
  - ADMIN でなければ `is_active = true` の条件を加える
  - 対応：FR-02〜FR-08
- [x] **Step 4：Controller に `keyword` を受け取らせる**
  - 変更：`backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`
  - `@RequestParam(required = false) String keyword` を追加し、新しい `list` を呼ぶ。Javadoc の `@param` と説明を更新する
  - 対応：FR-01
- [x] **Step 5：バックエンドのテストを追加する**（追加：`ResourceServiceTest`、`ResourceControllerTest`、新規 `ResourceSpecificationsTest`。実行は Build and Test）
  - 変更：`backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`
    - `keyword` が null、空文字、空白のみのとき、既存の経路（`findByIsActiveTrue(pageable)` など）が呼ばれ、`findAll(spec, pageable)` が呼ばれないこと
    - `keyword` があるとき、`findAll(spec, pageable)`（期間指定ありなら `findAll(spec)`）が呼ばれること
  - 変更：`backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`（H2 の実データで確認）
    - 名称に一致、説明に一致、大文字・小文字の無視、空白のみで全件、`%` と `_` が文字として扱われること、`category` との AND、`from`/`to`（占有の除外）との AND、MEMBER は `keyword` でも `is_active = false` が見えないこと、`description` が null のリソースが名称で見つかること
    - 新しいテストが使うリソースは、固定 ID で自分で追加し、`@AfterEach` で削除する。既存のシードデータは変更しない
  - 対応：受入条件の「ユニットテストを追加する」

### Frontend

- [x] **Step 6：Server Action に `keyword` を中継させる**
  - 変更：`frontend/src/server/actions/resources.ts`
  - `ListResourcesParams` に `keyword?: string` を追加し、指定があれば `queryParams.keyword` に入れる
  - 対応：FR-11
- [x] **Step 7：一覧ページで `keyword` を受け取る**
  - 変更：`frontend/src/app/(authenticated)/resources/page.tsx`
  - `SearchParams` に `keyword` を追加し、`listResourcesAction` と `ResourceFilterForm`（`defaultKeyword`）に渡す
  - `ResourceFilterForm` に `key` を渡す（D3）
  - `PaginationNav` は `query` の全キーを引き継ぐ実装なので、変更しない（`buildHref` のコードで確認済み）
  - 対応：FR-10、FR-11
- [x] **Step 8：フィルタフォームにキーワード入力欄を追加する**
  - 変更：`frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`
  - `defaultKeyword` の prop、`キーワード` のラベルと入力欄（`name="keyword"`、`data-testid="resource-filter-keyword-input"`）を追加する
  - 送信時：前後の空白を除いた値が空でなければ `keyword` を URL に付ける。空なら付けない
  - 「リセット」は既存どおり `/resources` へ遷移する（`keyword` も消える）
  - グリッドの列数を、4 項目が収まるように調整する
  - 対応：FR-09、FR-10
- [x] **Step 9：フロントエンドのテストを追加する**
  - 変更：`frontend/tests/unit/server/actions/resources.test.ts`
  - `listResourcesAction({ keyword: "x" })` が API に `keyword=x` を送ること、未指定なら `keyword` を付けないこと（MSW のハンドラーでクエリを検証）
  - 対応：D4

### Documentation

- [x] **Step 10：コード生成のサマリーを書く**
  - 新規：`Docs/spec/aidlc-docs/construction/resource-list-filter/code/code-summary.md`（Markdown のみ。変更したファイルの一覧、D1〜D4 の結果、Build and Test に持ち越す確認事項）
  - 仕様書は更新済みのため、`docs-next/` は変更しない

## この計画で実行しないこと

- テストの実行、Spotless と oxfmt の適用、Checkstyle と oxlint の実行（Build and Test で行う）
- DB マイグレーション、インフラ、デプロイ用の成果物（変更なし）
- コミット、push、PR の作成（学習者の確認後）

## 既知のリスクと確認方法

- **Spring Boot 4.0 の Spring Data JPA での `Specification` の API**（Step 4 までで `./gradlew compileJava` が成功し、解消済み。`Specification.allOf` と `JpaSpecificationExecutor` が使える）：このリポジトリでは使われておらず、私は事前にコンパイルして確認していない。Step 2 のあと、コンパイルが通ることを確認する。API が違えば、その場で計画に戻って修正する
- **H2（テスト）での `LOWER` と `LIKE ... ESCAPE`**：`description` は `TEXT` 列で、H2 では大きな文字列型として扱われる。Step 5 の Controller テストで、`description` への一致が実際に動くことを確認する。動かなければ、実装の見直しを提案する
- **本番の PostgreSQL**：テストは H2 で動くため、PostgreSQL での動作は、このテストだけでは確認できない。ローカルの PostgreSQL（Docker Compose）で、手動確認が必要な場合は Build and Test で案内する
- **画面の動作確認**：ブラウザのサインインはローカルで動かない。開発専用のロール別ログインボタンを使う（`CLAUDE.md` の記載）。Build and Test で、確認手順を案内する

## 想定する変更ファイル数

- 変更：9 ファイル（backend 5：`ResourceRepository`、`ResourceService`、`ResourceController`、`ResourceServiceTest`、`ResourceControllerTest`。frontend 4：`resources.ts`、`page.tsx`、`ResourceFilterForm.tsx`、`resources.test.ts`）
- 新規：2 ファイル（`ResourceSpecifications.java`、`code-summary.md`）
- 手順は全 10 ステップ
