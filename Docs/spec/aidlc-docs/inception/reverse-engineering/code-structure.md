# Code Structure

## Build System

- **Type**: backend は Gradle（Kotlin DSL）、frontend は pnpm
- **Configuration**: `backend/build.gradle.kts`（Spring Boot 4.0.6、Java 25、Spotless、Checkstyle）、`frontend/package.json`

## Key Classes/Modules

### backend（`backend/src/main/java/com/example/bookflow`）
- **domain**: `Department` `User` `Resource` `Reservation` `ApprovalStep`、列挙 `Role` `ResourceCategory` `ReservationStatus` `ApprovalStatus`、各 Repository（`JpaRepository` を継承したインターフェースのみ。JPA 実装クラスは無い）
- **application**: `ResourceService` `ReservationService` `ApprovalService` `UserService` `DepartmentService`、`exception/`（`BusinessException` と個別例外）
- **presentation**: `ResourceController` `ReservationController` `ApprovalController` `UserController` `AuthController` `DepartmentController`、`dto/`（record 12 個）、`exception/GlobalExceptionHandler`
- **infrastructure**: `config/`（OpenAPI、リクエストログ、WebMvc）、`security/`（SecurityConfig、`@CurrentUser`、JWT のロール変換、未登録ユーザー検査）

### Existing Files Inventory（本件で変更の候補になるもの）
- `backend/.../domain/ResourceRepository.java` - リソースの派生クエリ 6 本と悲観ロック用 `findByIdForUpdate`
- `backend/.../domain/Resource.java` - Entity（`name` は 100 文字、`description` は TEXT で null 可）
- `backend/.../application/ResourceService.java` - 一覧（`list`）、空き判定（`overlaps`）、CRUD
- `backend/.../presentation/ResourceController.java` - `GET /api/resources` は `category` `from` `to` `Pageable` を受ける
- `backend/src/test/.../application/ResourceServiceTest.java` - Mockito の単体テスト（`@Nested` で分類）
- `backend/src/test/.../presentation/ResourceControllerTest.java` - H2 の結合テスト（`JdbcTemplate` で直接 INSERT）
- `frontend/src/app/(authenticated)/resources/page.tsx` - 一覧ページ（Server Component）
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム（Client Component）
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`
- `frontend/tests/unit/server/actions/resources.test.ts` - Server Action の単体テスト（MSW）
- `docs-next/docs/spec/api-spec.md`、`screen-spec.md` - 仕様（Spec-first で先に更新する）

## Design Patterns

### 4 レイヤーアーキテクチャ
- **Location**: backend 全体
- **Purpose**: 責務の分離
- **Implementation**: 実際には application が presentation の DTO に依存している（厳密な一方向ではない）

### BFF（Server Action）
- **Location**: `frontend/src/server/actions/`
- **Purpose**: トークンを持つ API 呼び出しをサーバー側に閉じる
- **Implementation**: `createApiClient(getAccessToken)` が Bearer を付与し、zod で応答を検証する

## Critical Dependencies

### Spring Data JPA
- **Version**: Spring Boot 4.0.6 の BOM
- **Usage**: Repository の派生クエリ。`Specification` は現状使っていない
- **Purpose**: 永続化

### Zod
- **Version**: ^3.25
- **Usage**: API 応答と入力の検証
- **Purpose**: 型安全
