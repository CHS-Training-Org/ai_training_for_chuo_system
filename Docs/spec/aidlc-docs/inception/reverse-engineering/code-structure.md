# Code Structure

## Build System
- **Type**: Gradle Kotlin DSL（backend）、pnpm（frontend）
- **Configuration**: `backend/build.gradle.kts`（Spotless・Checkstyle）、`frontend/package.json`（oxlint・oxfmt・vitest・playwright）

## Key Classes/Modules

```text
presentation.ResourceController -> application.ResourceService -> domain.ResourceRepository -> domain.Resource
presentation.dto.ResourceResponse (9 フィールド)
```

### Existing Files Inventory（本課題で変更候補）
- `backend/.../presentation/ResourceController.java` - `list` が category / from / to / pageable を受ける。`keyword` を追加する候補
- `backend/.../application/ResourceService.java` - `list` / `listPaginated` / `listWithAvailabilityFilter` / `fetchAllCandidates`
- `backend/.../domain/ResourceRepository.java` - `findByCategory...` / `findByIsActiveTrue...` の派生クエリ（ページあり・なし）。keyword 検索は未対応
- `backend/.../domain/Resource.java` - `name`（VARCHAR 100）、`description`（TEXT, null 可）
- `backend/src/test/.../ResourceServiceTest.java`（`@Test` 17 件）、`ResourceControllerTest.java`（21 件）
- `frontend/src/app/(authenticated)/resources/page.tsx` - SearchParams: category / from / to / page
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - カテゴリ・from・to の入力、submit で URL を更新
- `frontend/src/server/actions/resources.ts` - `ListResourcesParams` と `listResourcesAction`
- `frontend/tests/unit/server/actions/resources.test.ts`、`tests/unit/msw/handlers.ts`
- `docs-next/docs/spec/api-spec.md`、`screen-spec.md` - 更新が必要な仕様

## Design Patterns
### 4 レイヤーアーキテクチャ
- **Location**: backend 全体
- **Purpose**: 責務分離
- **Implementation**: Controller は薄く、業務ルールは Service に集約

### URL パラメータ駆動のフィルタ
- **Location**: ResourceFilterForm / page.tsx
- **Implementation**: フォームが searchParams を更新し、Server Component が再取得

## Critical Dependencies
- Spring Boot 4.0.6 / Java 25 / Spring Data JPA
- Next.js ^15.5 / React ^19 / Zod ^3.25 / Tailwind ^4
