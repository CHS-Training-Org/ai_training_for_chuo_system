# Code Structure

## Build System
- **Type**: Gradle（Kotlin DSL）/ pnpm
- **Configuration**: `backend/build.gradle.kts`、`frontend/package.json`

## Key Classes/Modules
### Existing Files Inventory
- `backend/.../domain/Reservation.java` - 予約エンティティ（resource・requester は LAZY）
- `backend/.../domain/ReservationRepository.java` - 予約検索。`findAllFetch` / `findByStatusInFetch` は Pageable 必須の JOIN FETCH
- `backend/.../domain/ReservationStatus.java` - ステータス enum
- `backend/.../application/ReservationService.java` - 予約のユースケース。ロール判定は `currentUser.getRole() == Role.ADMIN`
- `backend/.../presentation/ReservationController.java` - `/api/reservations`
- `backend/.../presentation/dto/ReservationResponse.java` - 予約レスポンス DTO
- `backend/.../infrastructure/security/SecurityConfig.java` - 認証必須のみ。`@EnableMethodSecurity` 有効
- `backend/.../presentation/exception/`、`application/exception/` - 例外と統一エラー応答
- `frontend/src/server/actions/reservations.ts` - 予約の Server Actions
- `frontend/src/lib/api-client.ts` - BFF 共通クライアント（JSON 前提）
- `frontend/src/app/(authenticated)/admin/resources|users/page.tsx` - ADMIN 画面（`admin/layout.tsx` でロールガード）

## Design Patterns
### 行レベル認可を Service で行う
- **Location**: ReservationService
- **Purpose**: 本人 or ADMIN の判定
- **Implementation**: `@CurrentUser User` を受け取り Role を比較。`@PreAuthorize` は予約系では未使用

## Critical Dependencies
- Spring Boot 4.0 / Java 25 / Spring Data JPA / Next.js 15
