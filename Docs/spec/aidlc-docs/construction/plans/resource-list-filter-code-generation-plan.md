# Code Generation Plan — resource-list-filter

> この計画が Code Generation の唯一の手順書である。各手順を終えたら直後に `[x]` を付ける。

## Unit Context

- **Unit**: resource-list-filter（Issue #23、縦切り 1 Unit）
- **要件**: `Docs/spec/aidlc-docs/inception/requirements/requirements.md` の FR-01〜FR-14、NFR-01〜NFR-06
- **実行計画**: `Docs/spec/aidlc-docs/inception/plans/execution-plan.md` の「実装方針」
- **Dependencies**: なし（既存の `GET /api/resources` の拡張）
- **Database entities**: `resources`（読み取りのみ。スキーマ変更なし）

## 責務の分担

| クラス | 責務 | 持たないもの |
|---|---|---|
| `ResourceSpecifications`（domain） | 検索条件 1 つ分を JPA の述語（Predicate）に変換する部品を提供する。キーワードの小文字化と `\` `%` `_` のエスケープもここで行う（LIKE の書き方の都合なので） | 条件の組み合わせ方、trim、ロール判定 |
| `ResourceService`（application） | ユースケースとしての一覧取得。keyword の trim と空の扱い、ロールに応じた条件の選択、Specification の組み立て（AND）、from/to の空き判定とページング | SQL・Criteria API の書き方 |
| `ResourceRepository`（domain） | `Resource` の永続化と、Specification を受け取って検索を実行する窓口（`JpaSpecificationExecutor`）。悲観ロック付きの取得は従来どおり | 業務ルール、条件の組み立て |

## Steps

### 仕様書（Spec-first）

- [x] Step 1: `docs-next/docs/spec/api-spec.md` §`GET /api/resources` に `keyword` を追加する（パラメータ表、リクエスト例、FR-02〜FR-07 の注記）。FR-01〜07
- [x] Step 2: `docs-next/docs/spec/screen-spec.md` §`/resources` にキーワード入力欄、0 件の文言、ページ送りでの維持を追記する。FR-09〜FR-14
- [x] Step 3: `docs-next/docs/spec/requirements.md` §UC-02 に RES-09（キーワード検索）を追加する。判断事項 C

### バックエンド：Repository 層

- [x] Step 4: `domain/ResourceSpecifications.java` を新規作成する（`isActive` / `hasCategory` / `keywordContains`）
- [x] Step 5: `domain/ResourceRepository.java` に `JpaSpecificationExecutor<Resource>` を追加し、派生クエリ 6 本を削除する

### バックエンド：Business Logic 層

- [x] Step 6: `application/ResourceService.java` の `list` に `keyword` を追加し、trim と空の扱い、Specification の組み立て、2 つの経路での利用を実装する
- [x] Step 7: `ResourceServiceTest` の既存の `list_*` のスタブを書き換え、keyword のケースを追加する

### バックエンド：API 層

- [x] Step 8: `presentation/ResourceController.java` に `keyword` パラメータを追加する
- [x] Step 9: `ResourceControllerTest` に H2 を通す keyword のケースを追加する

### フロントエンド

- [x] Step 10: `server/actions/resources.ts` の `listResourcesAction` に `keyword` を追加する
- [x] Step 11: `resources/page.tsx` で keyword を受け渡し、0 件の文言を出し分ける
- [x] Step 12: `resources/ResourceFilterForm.tsx` の作業中の変更を整え、trim を加える（`data-testid` は計画から除外。E2E は別の段階で扱うため、今回は付けない）
- [x] Step 13: `tests/unit/server/actions/resources.test.ts` に keyword のケースを追加する

### ドキュメント

- [x] Step 14: `Docs/spec/aidlc-docs/construction/resource-list-filter/code/summary.md` に変更の要約を書く

DB マイグレーションとデプロイ成果物はなし（スキーマ変更なし、デプロイ構成の変更なし）。
