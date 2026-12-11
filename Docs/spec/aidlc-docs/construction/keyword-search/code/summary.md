# Code Generation Summary - keyword-search

## 変更ファイル
### 仕様書（Step 1）
- Modified: `docs-next/docs/spec/api-spec.md`（`keyword` パラメータ・注記・リクエスト例）
- Modified: `docs-next/docs/spec/screen-spec.md`（キーワード入力欄）

### バックエンド（Step 2〜8）
- Created: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`
- Modified: `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`（`JpaSpecificationExecutor` 追加、使われなくなった派生クエリ 6 本を削除）
- Modified: `backend/src/main/java/com/example/bookflow/application/ResourceService.java`
- Modified: `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`
- Created: `backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java`（19 件、H2 実 DB）
- Modified: `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`（keyword 9 件追加）
- Modified: `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`（新シグネチャ・Specification のモックに追従）

### フロントエンド（Step 9〜12）
- Modified: `frontend/src/server/actions/resources.ts`
- Modified: `frontend/src/app/(authenticated)/resources/page.tsx`
- Modified: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`
- Modified: `frontend/tests/unit/server/actions/resources.test.ts`（2 件追加）

重複ファイル（`*_modified` 等）は作成していない。

## 要件トレーサビリティ
| 要件 | 実装 | テスト |
|---|---|---|
| FR-01 部分一致 | `ResourceSpecifications.keywordMatches` | `ResourceSpecificationsTest`、`ResourceControllerTest` |
| FR-02 大文字小文字 | `lower()` 比較 | `ResourceSpecificationsTest.keyword_isCaseInsensitive_*` |
| FR-03 / FR-03a フォーム・初期値 | `ResourceFilterForm`、`page.tsx` | 画面は未自動テスト（Build and Test で手動確認） |
| FR-04 AND | `ResourceSpecifications.search` | `keywordAndCategory_*`、Controller の期間指定ケース |
| FR-05 未指定は従来どおり | `normalizeKeyword` が null を返す | `noKeyword_keepsExistingBehavior` |
| FR-06 active 出し分け | `search(…, !isAdmin, …)` | `keyword_adminSeesInactive_memberDoesNot`、Controller の ADMIN/MEMBER |
| `%` `_` リテラル | `escapeLike` | `keyword_percent_*`、`keyword_underscore_*` |
| 半角・全角スペース | `String.strip()` / FE `trim()` | `keyword_blank_*`、`normalizeKeyword_*` |

## 検証結果
- BE: `spotlessCheck checkstyleMain test` 成功（全件 pass。Checkstyle の main 側の警告 2 件はいずれも既存の `ReservationRepository`（32 行目・44 行目のメソッド名。本課題のファイルは 0 件））
- FE: `pnpm lint` / `pnpm format:check` / `tsc --noEmit` / `pnpm test`（82 件）成功
- ミューテーション確認：エスケープ除去で 3 件、期間指定分岐でキーワード無視で 1 件のテストが落ちることを確認
- 未実施：画面の目視確認、ドキュメントサイトのビルド（docs コンテナが再起動中で実行できなかった）
