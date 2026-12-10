# Code Structure

## Build System
- **Type**: Gradle（Kotlin DSL）/ pnpm
- **Configuration**: `backend/build.gradle.kts`, `frontend/package.json`

## Key Classes/Modules
### Existing Files Inventory（本課題で変更候補）
- `backend/.../presentation/ResourceController.java` - `list` が `category/from/to/pageable` を受ける
- `backend/.../application/ResourceService.java` - `list` / `listPaginated`（category × isAdmin の 4 分岐）/ `listWithAvailabilityFilter` / `fetchAllCandidates`（同じ 4 分岐）
- `backend/.../domain/ResourceRepository.java` - `findByIsActiveTrue` / `findByCategory` 系の派生クエリ（ページあり・なし）
- `backend/src/test/.../application/ResourceServiceTest.java`, `presentation/ResourceControllerTest.java` - 既存テスト
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム（category / from / to）
- `frontend/src/app/(authenticated)/resources/page.tsx` - SearchParams 型、`listResourcesAction` 呼び出し
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`（クエリ構築）
- `frontend/tests/unit/msw/handlers.ts` - MSW ハンドラ

## Design Patterns
### 派生クエリの組み合わせ爆発
- **Location**: ResourceRepository / ResourceService
- **Purpose**: category（有無）× isAdmin（真偽）を個別メソッドで分岐
- **Implementation**: 条件を 1 つ足すと分岐が倍になる（keyword 追加で 8 分岐）。Specification か @Query への切り替えが設計判断点

## Critical Dependencies
### Spring Data JPA
- **Version**: Spring Boot 4.0 管理下
- **Usage**: Repository 派生クエリ
- **Purpose**: 永続化
