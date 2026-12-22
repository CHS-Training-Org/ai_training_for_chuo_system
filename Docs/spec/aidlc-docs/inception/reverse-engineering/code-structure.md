# Code Structure

## Build System

- **Type**: backend は Gradle（Kotlin DSL）、frontend は pnpm
- **Configuration**: `backend/build.gradle.kts`（Spring Boot 4.0.6、Java 25、Spotless、Checkstyle）、`frontend/package.json`

## Key Classes/Modules

### backend（`backend/src/main/java/com/example/bookflow`）
- **domain**: `Department` `User` `Resource` `Reservation` `ApprovalStep`、列挙 `Role` `ResourceCategory` `ReservationStatus` `ApprovalStatus`、各 Repository（`JpaRepository` を継承したインターフェースのみ）、`ResourceSpecifications`（検索条件の部品）
- **application**: `ResourceService` `ReservationService` `ApprovalService` `UserService` `DepartmentService`、`exception/`（`BusinessException`、`ReservationConflictException` など）
- **presentation**: `ResourceController` `ReservationController` `ApprovalController` `UserController` `AuthController` `DepartmentController`、`dto/`（record）、`exception/GlobalExceptionHandler`
- **infrastructure**: `config/`（OpenAPI、リクエストログ、WebMvc）、`security/`（SecurityConfig、`@CurrentUser`、JWT のロール変換、未登録ユーザー検査）

### Existing Files Inventory（本件で変更の候補になるもの）
- `backend/src/main/resources/db/migration/V001__create_initial_schema.sql` - 初期スキーマ（`reservations` の定義を含む）。次の番号は `V002`
- `backend/src/main/java/com/example/bookflow/domain/Reservation.java` - Entity（ファクトリ `create`、`update`、`cancel`、`markApproved`、`markRejected`）
- `backend/src/main/java/com/example/bookflow/domain/ReservationRepository.java` - 予約の取得（`findByResource_IdAndStatusIn` など）
- `backend/src/main/java/com/example/bookflow/application/ReservationService.java` - 申請（`create`、L147）、重複判定（`checkConflict`、L306）、変更、キャンセル
- `backend/src/main/java/com/example/bookflow/application/ApprovalService.java` - 承認フロー。`createInitialStep`（L80）が、予約 1 件につき承認ステップ 1 件を作る
- `backend/src/main/java/com/example/bookflow/presentation/ReservationController.java` - `POST /api/reservations`（単一オブジェクトを 201 で返す）
- `backend/src/main/java/com/example/bookflow/presentation/dto/CreateReservationRequest.java`、`ReservationResponse.java` - 申請の入力と応答
- `backend/src/test/java/.../application/ReservationServiceTest.java`（19 件）、`presentation/ReservationControllerTest.java`（19 件）、`support/BaseControllerTest.java`
- `frontend/src/app/(authenticated)/reservations/new/page.tsx`、`ReservationForm.tsx` - 予約申請フォーム
- `frontend/src/lib/schemas/reservation.ts` - 入力スキーマ（`'use server'` ファイルから Zod を export できないため分離）
- `frontend/src/server/actions/reservations.ts` - `createReservationAction`（戻り値は単一の `ReservationResponse`）
- `frontend/src/lib/types/api.ts` - `ReservationResponseSchema`
- `frontend/tests/unit/server/actions/reservations.test.ts`（MSW）
- `docs-next/docs/spec/er-diagram.md`、`api-spec.md`、`screen-spec.md`、`requirements.md` - 仕様（Spec-first で先に更新する）

## Design Patterns

### 4 レイヤーアーキテクチャ
- **Location**: backend 全体
- **Purpose**: 責務の分離
- **Implementation**: application が presentation の DTO に依存している（厳密な一方向ではない）

### BFF（Server Action）
- **Location**: `frontend/src/server/actions/`
- **Purpose**: トークンを持つ API 呼び出しをサーバー側に閉じる
- **Implementation**: `createApiClient(getAccessToken)` が Bearer を付与し、zod で応答を検証する

### 悲観ロックによる重複予約の直列化
- **Location**: `ResourceRepository.findByIdForUpdate`（`@Lock(PESSIMISTIC_WRITE)`）
- **Purpose**: 同一リソースへの予約の並行申請を、トランザクション終了まで直列化する
- **Implementation**: ロックの粒度はリソース行単位。`ReservationService.create` と `update`、`ApprovalService.approve` が使う

## Critical Dependencies

### Spring Data JPA
- **Version**: Spring Boot 4.0.6 の BOM
- **Usage**: Repository の派生クエリと `@Query`、`Specification`
- **Purpose**: 永続化

### Zod
- **Version**: ^3.25
- **Usage**: API 応答と入力の検証
- **Purpose**: 型安全
