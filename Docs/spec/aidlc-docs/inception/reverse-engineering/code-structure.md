# Code Structure

## Build System

- **Type**: Gradle Kotlin DSL（backend、Spring Boot 4.0.6 / Java 25）、pnpm（frontend、Next.js 15 / React 19）
- **Configuration**: `backend/build.gradle.kts`、`frontend/package.json`

## Existing Files Inventory（本課題の候補ファイル）

Backend
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources` の `@RequestParam`（`category`/`from`/`to`/`pageable`）。`keyword` 追加の入口
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list`。`listPaginated`（期間なし）と `listWithAvailabilityFilter`（期間あり、全件取得して Java で除外後に手動ページ分割）、`fetchAllCandidates`
- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリ 6 本（`findByIsActiveTrue`、`findByCategoryAndIsActiveTrue`、`findByCategory`、それぞれページあり/なし）
- `backend/src/main/java/com/example/bookflow/domain/Resource.java` - `name`（VARCHAR 100）、`description`（TEXT、null 可）
- `backend/src/main/java/com/example/bookflow/presentation/dto/ResourceResponse.java` - 応答 DTO（変更不要）
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Mockito 単体テスト（`@Nested` 構成、命名は `method_condition_expected`）
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - H2 を使う結合テスト（`BaseControllerTest` 継承）

Frontend
- `frontend/src/app/(authenticated)/resources/page.tsx` - Server Component。`SearchParams` に `category`/`from`/`to`/`page`。`PaginationNav` に `query={params}` を渡している
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - Client Component。`FormData` から値を取り `URLSearchParams` を組み立てて `router.push`
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`、`ListResourcesParams`
- `frontend/tests/unit/server/actions/resources.test.ts`、`frontend/tests/unit/msw/handlers.ts` - 既存の Server Action テストと MSW ハンドラ

## Design Patterns

### 派生クエリの組み合わせ爆発
- **Location**: `ResourceRepository` / `ResourceService.listPaginated`・`fetchAllCandidates`
- **Purpose**: ロール（ADMIN か）× カテゴリ有無 × ページ有無で別メソッドを用意している
- **Implementation**: 条件を 1 つ足すと、メソッドと分岐が倍になる。キーワードを足す設計判断はここが焦点

### 期間フィルタの Java 側除外
- **Location**: `ResourceService.listWithAvailabilityFilter`
- **Implementation**: 候補を全件取得し、占有リソース ID を除外して `PageImpl` を手組みする。キーワードで候補を先に絞ると、この経路でも件数が減る

## Critical Dependencies

- Spring Data JPA（`ddl-auto: validate`、カラム整合が必要）
- テストは H2。JPQL の `lower()` / `like` は H2 と PostgreSQL の両方で動く。`ILIKE` は JPQL 標準ではない
