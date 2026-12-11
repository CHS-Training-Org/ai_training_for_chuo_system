# Code Structure

## Build System

- **Type**: Gradle（Kotlin DSL）/ pnpm
- **Configuration**: `backend/build.gradle.kts`、`frontend/package.json`

## Existing Files Inventory（本課題の変更候補）

### Backend

- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources`。`keyword` の受け取りを追加する候補
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list` / `listPaginated` / `listWithAvailabilityFilter` / `fetchAllCandidates`。検索条件の伝搬を追加する候補
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリの集合。検索ロジックの追加先
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - エンティティ。`name`（length 100）、`description`（TEXT、null 可）
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Mockito によるユニットテスト（`list` 系あり）
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - Controller テスト

### Frontend

- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム（Client）。`keyword` 入力欄の追加先
- `frontend/src/app/(authenticated)/resources/page.tsx` - `SearchParams` 型と、`ResourceFilterForm` への `default*` の受け渡し
- `frontend/src/server/actions/resources.ts` - `ListResourcesParams` と `queryParams` の組み立て
- `frontend/tests/unit/server/actions/resources.test.ts` - Server Action のテスト
- `frontend/tests/unit/msw/handlers.ts` - MSW モック（`/api/backend/resources`）

## Design Patterns

### 派生クエリのメソッド増殖

- **Location**: `ResourceRepository`
- **Purpose**: ロール（有効のみ/全件）、カテゴリ（有/無）、ページ（有/無）の組み合わせごとに別メソッドを持つ
- **Implementation**: Spring Data の派生クエリ。keyword を足すと組み合わせが倍になる点に注意

### 空きフィルタの Java 側判定

- **Location**: `ResourceService.listWithAvailabilityFilter`
- **Purpose**: 全候補取得後に占有を除外し、手動でページ分割する

## Critical Dependencies

- Spring Data JPA（ORM）、H2（テスト DB）。H2 と PostgreSQL の差（`ILIKE` は H2 では使えない）が検索実装の制約になる
