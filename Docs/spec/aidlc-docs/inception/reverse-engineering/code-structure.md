# Code Structure

## Build System

- **Type**: backend は Gradle（Kotlin DSL）、frontend は pnpm
- **Configuration**: `backend/build.gradle.kts`（Spotless、Checkstyle 付き）、`frontend/package.json`（`oxlint`、`oxfmt`、`vitest`、`playwright`）

## Key Classes/Modules

```
presentation  ResourceController --> ResourceService (application)
application   ResourceService    --> ResourceRepository, ReservationRepository (domain)
domain        Resource (entity), ResourceCategory (enum), ResourceRepository (interface)
presentation  dto/ResourceResponse (record, 9 fields)
```

### Existing Files Inventory（本課題で変更の候補になるもの）

- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources` の入力受付。`keyword` パラメータの追加先
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - ロール別一覧、空き判定、手動ページング。`list` / `listPaginated` / `listWithAvailabilityFilter` / `fetchAllCandidates` が対象
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 独自の派生クエリ 6 本（ページング付き 3、全件 3）と、`JpaRepository` 標準の `findAll` 2 本（ページング付き、全件）。検索ロジックの追加先
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - エンティティ。`name`（length 100）、`description`（TEXT）
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Mockito 単体テスト
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - コントローラテスト
- `frontend/src/app/(authenticated)/resources/page.tsx` - 一覧画面。`SearchParams` に `keyword` を追加する
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム。入力欄の追加先
- `frontend/src/server/actions/resources.ts` - `listResourcesAction` と `ListResourcesParams`。`keyword` の中継を追加する
- `frontend/src/components/ui/pagination-nav.tsx` - `query` を引き継いでページ送りする。`keyword` が引き継がれるかの確認対象
- `frontend/tests/unit/server/actions/` - Server Action のテスト置き場（MSW を使う）

## Design Patterns

### Controller は薄く、業務ルールは Service
- **Location**: `ResourceController` / `ResourceService`
- **Purpose**: 認可と入力検証は Controller、業務ルールは Service に置く
- **Implementation**: Controller は `from`/`to` の同時指定だけを検証し、残りを Service に渡す

### 派生クエリによる Repository
- **Location**: `ResourceRepository`
- **Purpose**: ロールとカテゴリの組み合わせごとにメソッドを定義する
- **Implementation**: `findByCategoryAndIsActiveTrue(...)` のような Spring Data の命名規則。`@Query` は悲観ロック用の `findByIdForUpdate` のみ

### URL を状態とするフィルタ
- **Location**: `ResourceFilterForm` と `page.tsx`
- **Purpose**: フィルタ条件を URL の searchParams に持たせ、Server Component が再取得する
- **Implementation**: `router.push('/resources?...')`。空の値はパラメータに付けない

## Critical Dependencies

### Spring Data JPA
- **Version**: Spring Boot 4.0.6 の BOM
- **Usage**: `ResourceRepository`
- **Purpose**: 永続化。`Specification` を使う場合は `JpaSpecificationExecutor` の追加が必要（現状は未適用）

### zod
- **Version**: ^3.25.76
- **Usage**: `ResourceResponseSchema`（`src/lib/types/api.ts`）
- **Purpose**: API レスポンスの検証
