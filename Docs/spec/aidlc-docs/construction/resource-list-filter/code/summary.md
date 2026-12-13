# Code Generation Summary — resource-list-filter

- **Unit**: resource-list-filter（Issue #23）
- **ブランチ**: feature/CHS-NAGASHIMA-TAKUYA/23-resource-list-filter
- **計画**: `Docs/spec/aidlc-docs/construction/plans/resource-list-filter-code-generation-plan.md`（Step 1〜14 完了）

## 変更の要約

`GET /api/resources` に任意パラメータ `keyword` を追加し、リソース名・説明の部分一致（大文字小文字を区別しない）で絞り込めるようにした。一覧の取得は派生クエリから Specification に置き換えた。

### 仕様書（Spec-first）

| ファイル | 変更 |
|---|---|
| `docs-next/docs/spec/api-spec.md` | `keyword` パラメータと注記を追加 |
| `docs-next/docs/spec/screen-spec.md` | `/resources` のキーワード入力欄、0 件の文言 |
| `docs-next/docs/spec/requirements.md` | UC-02 に RES-09 を追加 |

### バックエンド

| ファイル | 変更 |
|---|---|
| `domain/ResourceSpecifications.java`（新規） | `isActive` / `hasCategory` / `keywordContains`（小文字化と `\` `%` `_` のエスケープを含む） |
| `domain/ResourceRepository.java` | `JpaSpecificationExecutor<Resource>` を追加し、派生クエリ 6 本を削除 |
| `application/ResourceService.java` | `list` に `keyword`、trim と空の扱い、Specification の AND 組み立て |
| `presentation/ResourceController.java` | `keyword` パラメータを追加 |
| `ResourceSpecificationsTest`（新規）・`ResourceServiceTest`・`ResourceControllerTest` | keyword のケースを追加、既存スタブを書き換え |

### フロントエンド

| ファイル | 変更 |
|---|---|
| `server/actions/resources.ts` | `keyword` をクエリに載せる |
| `resources/page.tsx` | keyword の受け渡し、0 件の文言の出し分け |
| `resources/ResourceFilterForm.tsx` | キーワード入力欄、trim、グリッドを 4 項目に対応 |
| `tests/unit/server/actions/resources.test.ts` | keyword のケースを追加 |

## 計画からの変更

- Step 12 の `data-testid` は計画から除外した（今回は付けていない）。

## Build and Test の結果（2026-12-13 実行）

| 項目 | コマンド | 結果 |
|---|---|---|
| BE フォーマット | `./gradlew spotlessCheck` | 成功 |
| BE Checkstyle | `./gradlew checkstyleMain checkstyleTest` | 成功（ビルドは通る。警告あり、下記） |
| BE テスト | `./gradlew test` | 成功（141 件、失敗 0、スキップ 0） |
| FE lint | `pnpm lint` | 成功 |
| FE format | `pnpm format:check` | 成功 |
| FE テスト | `pnpm test` | 成功（10 ファイル、82 件） |

- Checkstyle は警告のみで失敗にはならない。`ResourceControllerTest`・`ResourceServiceTest`・`ResourceSpecificationsTest` にも `MethodName` 警告（テスト名のアンダースコア）があり、既存のテストと同じ命名に揃えたもの。`ResourceSpecifications` などの本番コードの警告はない。
- `./gradlew spotlessApply` は実行していない（`spotlessCheck` のみ）。
- E2E（`pnpm test:e2e`）と CI は未実行。
