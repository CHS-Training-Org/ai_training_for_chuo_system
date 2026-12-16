# API Documentation

## REST APIs

全て `/api` 配下。認可は `SecurityConfig` の `anyRequest().authenticated()` と `@PreAuthorize` の組み合わせ。Swagger と `/actuator/health` は認証不要。

| メソッド | パス | Controller | ロール |
|---|---|---|---|
| GET | `/api/resources` | ResourceController | 認証済み全員（非 ADMIN は有効なリソースのみ） |
| POST | `/api/resources` | ResourceController | ADMIN |
| GET | `/api/resources/{id}` | ResourceController | 全員 |
| PUT | `/api/resources/{id}` | ResourceController | ADMIN |
| PATCH | `/api/resources/{id}/status` | ResourceController | ADMIN |
| GET | `/api/resources/{id}/availability` | ResourceController | 全員 |
| GET | `/api/reservations` | ReservationController | 全員（本人または ADMIN を Service で判定） |
| POST | `/api/reservations` | ReservationController | 全員 |
| GET | `/api/reservations/{id}` | ReservationController | 本人または ADMIN |
| PUT | `/api/reservations/{id}` | ReservationController | 本人または ADMIN |
| POST | `/api/reservations/{id}/cancel` | ReservationController | 本人または ADMIN |
| GET | `/api/approvals/pending` | ApprovalController | APPROVER、ADMIN |
| POST | `/api/approvals/{stepId}/approve` | ApprovalController | APPROVER、ADMIN |
| POST | `/api/approvals/{stepId}/reject` | ApprovalController | APPROVER、ADMIN |
| GET | `/api/users` | UserController | ADMIN |
| GET | `/api/users/me` | AuthController | 認証済み全員 |
| POST | `/api/auth/signout` | AuthController | 認証不要 |
| GET | `/api/departments` | DepartmentController | 認証済み全員 |

### GET /api/resources（本件の対象）
- **Purpose**: リソース一覧
- **Request**: クエリ `category`（任意）、`from` と `to`（任意、同時指定必須）、`page`、`size`（既定 20）
- **Response**: `Page<ResourceResponse>`（Spring のページ形式）
- **Errors**: `from` と `to` の片方のみで 400 `VALIDATION_ERROR`

## Internal APIs

### ResourceService.list
- **Methods**: `Page<ResourceResponse> list(ResourceCategory category, LocalDateTime from, LocalDateTime to, boolean isAdmin, Pageable pageable)`
- **Parameters**: 上記のとおり。`isAdmin` で無効リソースを含めるかを決める
- **Return Types**: `Page<ResourceResponse>`

### ResourceRepository
- **Methods**: `findByIsActiveTrue`、`findByCategoryAndIsActiveTrue`、`findByCategory`（それぞれ Page 版と List 版）、`findByIdForUpdate`（悲観ロック）

## Data Models

### Resource
- **Fields**: `id`（UUID）、`name`（必須・100 文字）、`category`（列挙）、`capacity`、`location`（200 文字）、`requiresApproval`、`isActive`、`description`（TEXT・null 可）、`createdAt`
- **Relationships**: `Reservation` が `Resource` を参照
- **Validation**: 作成・更新のリクエスト DTO（Bean Validation）
