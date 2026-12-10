# Code Generation 要約: resource-list-filter

計画: `Docs/spec/aidlc-docs/construction/plans/resource-list-filter-code-generation-plan.md`（全 15 ステップ完了）

## 変更したファイル

### 仕様書（Spec-first）
- Modified: `docs-next/docs/spec/api-spec.md`（`GET /api/resources` に `keyword`、挙動の説明、一覧表の説明）
- Modified: `docs-next/docs/spec/screen-spec.md`（`/resources` にキーワード入力欄、ページネーションの説明、画面一覧の説明）
- Modified: `docs-next/docs/spec/requirements.md`（UC-02 に RES-09 を追加）

### バックエンド
- Created: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java`
- Modified: `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java`（`JpaSpecificationExecutor` を継承。参照のなくなった派生クエリ 6 本を削除）
- Modified: `backend/src/main/java/com/example/bookflow/application/ResourceService.java`（`list` に `keyword` を追加。4 分岐を `Specification` の合成に置き換え）
- Modified: `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java`（`keyword` の受け取り、前後の空白の除去、100 文字の検証）

### バックエンドのテスト
- Created: `backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java`（H2 に対する 14 件）
- Modified: `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java`（スタブの対象を `findAll(Specification...)` に変更。`keyword` の 3 件を追加）
- Modified: `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java`（`keyword` の 12 件を追加）

### フロントエンド
- Modified: `frontend/src/server/actions/resources.ts`
- Modified: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx`
- Modified: `frontend/src/app/(authenticated)/resources/page.tsx`
- Modified: `frontend/tests/unit/server/actions/resources.test.ts`（2 件を追加）
- Created: `frontend/tests/unit/resources/ResourceFilterForm.test.tsx`（7 件）
- 変更なし: `frontend/tests/unit/msw/handlers.ts`（固定レスポンスを返すだけで `keyword` に依存しないため）

## 検証結果

| 項目 | 結果 |
|---|---|
| `./gradlew test`（全体） | BUILD SUCCESSFUL |
| `./gradlew spotlessCheck` | 通過 |
| `./gradlew checkstyleMain` | warning 2 件（`ReservationRepository` の既存メソッド名。今回の変更とは無関係） |
| `pnpm lint` / `pnpm format:check` | 通過 |
| `pnpm test` | 11 ファイル 89 件 pass |
| `npx tsc --noEmit` | エラーなし |
| `bash scripts/build-docs.sh` | 成功 |

## 受入条件との対応

| 受入条件 | 確認したもの |
|---|---|
| キーワードで絞り込むと、名前または説明に含む結果のみが表示される | `ResourceSpecificationsTest`、`ResourceControllerTest` |
| キーワードを空にして「絞り込む」を押すと、条件が解除される | `ResourceFilterForm.test.tsx`、`ResourceControllerTest`（空白のみ） |
| カテゴリ・期間フィルタと同時に指定できる（AND） | `ResourceSpecificationsTest`、`ResourceServiceTest`、`ResourceControllerTest` |
| `keyword` 未指定時の動作は既存と変わらない | 既存の `ResourceControllerTest`、`ResourceServiceTest`（スタブの対象のみ変更） |
| 既存テストが引き続き pass する | `./gradlew test` 全体 |
| 検索ロジックのユニットテストをバックエンドに追加する | `ResourceSpecificationsTest`、`ResourceServiceTest`、`ResourceControllerTest` |

## 留意点

- **要件 ID**: シートの RES-01 から RES-04（キーワード検索）は、`requirements.md` の既存の RES-01 から RES-04 と番号が衝突する。`requirements.md` には RES-09 として追加した。
- **既存テストの変更**: `ResourceServiceTest` の既存 4 件は、リポジトリのモックのスタブ対象を `findAll(Specification...)` に変えた。検証の意図は変えていない。
- **PostgreSQL**: ローカルでは H2（PostgreSQL モード）でのみ検証した。`lower()` と `like ... escape` は標準 SQL。
- **範囲外**: Playwright の結合テスト（Q10 で含めないと決定）。
