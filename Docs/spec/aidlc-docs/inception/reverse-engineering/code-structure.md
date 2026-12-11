# Code Structure

## Build System
- **Type**: Gradle (Kotlin DSL)、Spotless + Checkstyle / pnpm（oxlint・oxfmt）

## Existing Files Inventory（本課題の変更候補）
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `list` が `category`/`from`/`to`/`pageable` を受ける
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list` / `listPaginated` / `listWithAvailabilityFilter` / `fetchAllCandidates`
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリのみ。検索用クエリは無い
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - `name`（VARCHAR 100）、`description`（TEXT, null 可）
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - `list_*` テスト 4 件
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - 一覧のコントローラテスト
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - category/from/to の 3 入力。`FormData` → `URLSearchParams` → `router.push`
- `frontend/src/app/(authenticated)/resources/page.tsx` - `SearchParams` 型（category/from/to/page）。`listResourcesAction` に渡す
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`（`ListResourcesParams` → クエリ文字列）
- `frontend/tests/unit/server/actions/resources.test.ts` - `listResourcesAction` のテスト
- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`、`screen-spec.md` §`/resources`

## Design Patterns
### 派生クエリ + Java 側フィルタ
- **Location**: ResourceRepository / ResourceService
- **Purpose**: 空き確認を DB ではなく Java 側で判定するため全件取得が必要
- **Implementation**: `from`/`to` 指定時のみ全件取得 → 手動ページング

## Critical Dependencies
- Spring Data JPA（派生クエリ・`@Query`・`Specification` が使える）
