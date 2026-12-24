# Code Structure

## Build System
- **Type**: Gradle Kotlin DSL（backend）/ pnpm（frontend）
- **Configuration**: `backend/build.gradle.kts`（Spotless・Checkstyle）、`frontend/package.json`（oxlint・oxfmt・Vitest）

## Existing Files Inventory（今回の課題の変更候補）
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources` の受け口。`keyword` 追加の候補
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - 一覧ロジック（`list` / `listPaginated` / `listWithAvailabilityFilter` / `fetchAllCandidates`）
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリ 6 本
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - エンティティ（`name`・`description` を持つ）
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Service テスト（`list_*`）
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - 結合テスト（`BaseControllerTest` + JdbcTemplate で seed）
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム（client）
- `frontend/src/app/(authenticated)/resources/page.tsx` - 一覧ページ（RSC）。`SearchParams` に category/from/to/page
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`（`ListResourcesParams`）
- `frontend/tests/unit/server/actions/resources.test.ts` - Server Action のテスト（MSW）
- `docs-next/docs/spec/api-spec.md` §リソース / `screen-spec.md` §`/resources` - 更新対象の仕様

## Design Patterns
### 4 レイヤー + Service 集約
- **Location**: backend 全体
- **Purpose**: Controller を薄く保ち、業務ルールを Service に置く

### URL を状態とするフィルタ
- **Location**: ResourceFilterForm / page.tsx
- **Purpose**: 絞り込み条件を searchParams に持ち、サーバーコンポーネントで再取得する

## Critical Dependencies
- Spring Data JPA（派生クエリ・`@Query`・`Specification`）、Zod（`ResourceResponseSchema`）、MSW（FE テスト）
