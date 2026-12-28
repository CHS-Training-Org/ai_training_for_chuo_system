# Code Structure

## Build System

- **Type**: バックエンドは Gradle（Kotlin DSL）、フロントエンドは pnpm。
- **Configuration**: `backend/build.gradle.kts`（Java 25、Spring Boot 4.0.6、Spotless、Checkstyle）、`frontend/package.json`、`frontend/vitest.config.ts`、`frontend/playwright.config.ts`。

## Key Classes/Modules

```mermaid
flowchart LR
  ResourceController --> ResourceService
  ResourceService --> ResourceRepository
  ResourceService --> ReservationRepository
  ResourceRepository --> Resource
  ResourceService --> ResourceResponse
```

### Existing Files Inventory（課題に関係するもの）

バックエンド
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources` ほかのエンドポイント。`category`・`from`・`to`・`pageable` を受ける。
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - 一覧の分岐（`listPaginated` と `listWithAvailabilityFilter`）、空き判定、CRUD。
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリ 6 本（有効のみ・ADMIN 用 × カテゴリ有無 × ページ有無）と悲観ロック用クエリ。
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - エンティティ。`name`（100 文字）、`description`（TEXT、null 可）。
- `backend/src/main/resources/db/migration/V001__create_initial_schema.sql` - `resources` テーブル定義。
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Mockito によるユニットテスト（`List_` ネストに一覧のテスト 4 件）。
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - H2 上の結合テスト（シードを投入し、一覧のテストを含む）。

フロントエンド
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム（クライアントコンポーネント）。
- `frontend/src/app/(authenticated)/resources/page.tsx` - 一覧ページ（サーバーコンポーネント）。
- `frontend/src/server/actions/resources.ts` - `listResourcesAction` ほか。
- `frontend/tests/unit/server/actions/resources.test.ts` - Server Action のユニットテスト。
- `frontend/tests/unit/msw/handlers.ts` - MSW のハンドラ。

`listResourcesAction` の他の呼び出し元: `admin/resources/page.tsx`、`reservations/new/page.tsx`。

## Design Patterns

### 4 レイヤー
- **Location**: `backend/.../{domain,application,presentation,infrastructure}`
- **Purpose**: 責務の分離。
- **Implementation**: Controller は薄く、業務ルールは Service に置く。

### URL を状態の源にするフィルタ
- **Location**: `ResourceFilterForm.tsx` と `page.tsx`
- **Purpose**: フィルタ条件を URL に載せ、サーバーコンポーネントで取得する。
- **Implementation**: フォーム送信で `URLSearchParams` を組み立てて `router.push` する。

## Critical Dependencies

- **Spring Data JPA**（Spring Boot 4.0.6 の BOM）: 派生クエリと `@Query` を使う。
- **zod 3.25**: API レスポンスの検証。
- **MSW 2.15 / Vitest 3.2**: フロントエンドのテスト。
