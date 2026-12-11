# Code Structure

## Build System
- **Type**: Gradle（Kotlin DSL）/ pnpm
- **Configuration**: `backend/build.gradle.kts`、`frontend/package.json`

## Key Classes/Modules
```mermaid
flowchart TD
    RC["ReservationController"] --> RS["ReservationService"]
    RS --> RR["ReservationRepository"]
    RR --> R["Reservation Entity"]
    RC --> DTO["ReservationResponse"]
```

### Existing Files Inventory（本課題で変更・参照する候補）
- `backend/.../presentation/ReservationController.java` - `/api/reservations`。`@PreAuthorize` 不使用、所有権チェックは Service
- `backend/.../application/ReservationService.java` - `list(currentUser, statuses, pageable)`。ADMIN 全件 / 他は本人分
- `backend/.../domain/ReservationRepository.java` - JOIN FETCH 付きのページング JPQL 群。期間（from/to）での絞り込みは未実装
- `backend/.../domain/Reservation.java` - 予約エンティティ。目的 `purpose`、`status` を持つ
- `backend/.../domain/ResourceSpecifications.java` - `Specification` 合成の前例（キーワード・カテゴリ）
- `backend/.../presentation/dto/ReservationResponse.java` - 予約 DTO（12 フィールド）
- `backend/.../presentation/ResourceController.java`・`UserController.java` - `@PreAuthorize("hasRole('ADMIN')")` の前例
- `backend/.../infrastructure/security/SecurityConfig.java` - `anyRequest().authenticated()`、`@EnableMethodSecurity`
- `frontend/src/lib/api-client.ts` - JSON 専用の BFF クライアント
- `frontend/src/app/(authenticated)/admin/layout.tsx` - `/admin/*` の ADMIN ガード（403 画面）
- `frontend/src/components/layout/nav-items.ts` - ロール別ナビ（ADMIN: リソース管理・ユーザー管理）
- `frontend/src/app/api/auth/[...all]/route.ts` - 既存の Route Handler の前例

## Design Patterns
### Specification 合成
- **Location**: `ResourceSpecifications`
- **Purpose**: 任意条件の AND 合成
### DTO の record + `from()` ファクトリ
- **Location**: `presentation/dto`

## Critical Dependencies
- Spring Boot 4.0 / Java 25、springdoc-openapi 3.0.1、Next.js 15 / React 19。CSV ライブラリ（opencsv 等）は未導入。
