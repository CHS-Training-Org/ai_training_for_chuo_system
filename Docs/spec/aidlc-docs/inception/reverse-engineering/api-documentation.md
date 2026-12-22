# API Documentation

## REST APIs

全て `/api` 配下。認可は `SecurityConfig` の `anyRequest().authenticated()` と `@PreAuthorize` の組み合わせ。Swagger と `/actuator/health` は認証不要。

| メソッド | パス | Controller | ロール |
|---|---|---|---|
| GET | `/api/resources` | ResourceController | 認証済み全員（`keyword` `category` `from` `to` `page` `size`） |
| POST | `/api/resources` | ResourceController | ADMIN |
| GET | `/api/resources/{id}` | ResourceController | 全員 |
| PUT | `/api/resources/{id}` | ResourceController | ADMIN |
| PATCH | `/api/resources/{id}/status` | ResourceController | ADMIN |
| GET | `/api/resources/{id}/availability` | ResourceController | 全員 |
| GET | `/api/reservations` | ReservationController | 全員（本人または ADMIN を Service で判定） |
| POST | `/api/reservations` | ReservationController | 全員 |
| GET | `/api/reservations/{id}` | ReservationController | 本人または ADMIN |
| PUT | `/api/reservations/{id}` | ReservationController | 本人（`PENDING` のみ） |
| POST | `/api/reservations/{id}/cancel` | ReservationController | 本人または ADMIN |
| GET | `/api/approvals/pending` | ApprovalController | APPROVER、ADMIN |
| POST | `/api/approvals/{stepId}/approve` | ApprovalController | APPROVER、ADMIN |
| POST | `/api/approvals/{stepId}/reject` | ApprovalController | APPROVER、ADMIN |
| GET | `/api/users` | UserController | ADMIN |
| GET | `/api/users/me` | AuthController | 認証済み全員 |
| POST | `/api/auth/signout` | AuthController | 認証不要 |
| GET | `/api/departments` | DepartmentController | 認証済み全員 |

### POST /api/reservations（本件の対象）
- **Purpose**: 予約の申請。現状は 1 件ずつ登録する
- **Request**（`CreateReservationRequest`）: `resourceId`（必須、UUID）、`startAt`・`endAt`（必須、オフセットなしの日時）、`purpose`（必須、255 文字以内）、`attendeesCount`（任意、正の整数）。Bean Validation の違反は 400 `VALIDATION_ERROR`
- **Response**: `201 Created`、単一の `ReservationResponse`（`id` `resourceId` `resourceName` `requesterId` `requesterName` `startAt` `endAt` `purpose` `attendeesCount` `status` `createdAt` `updatedAt`）
- **処理順序**: リソースを悲観ロック付きで取得（無ければ 404）、`endAt` が `startAt` より後かを検証（違反は `BusinessException` で 422 `VALIDATION_ERROR`）、重複チェック（`checkConflict`。重複なら 409 `RESERVATION_CONFLICT`）、ステータスを決定（承認要否で `PENDING` か `APPROVED`）、保存、`requires_approval = true` のとき承認ステップを作成（承認者が不在なら 422 `APPROVER_NOT_AVAILABLE`）
- **Errors**: 400（入力検証）、401、404（リソースなし）、409（重複）、422（日時の整合性、承認者不在）

## Internal APIs

### ReservationService.create
- **Methods**: `ReservationResponse create(CreateReservationRequest req, User requester)`
- **Parameters**: 申請の入力と、認証済みユーザー
- **Return Types**: `ReservationResponse`（1 件）

### ReservationService.checkConflict（private）
- **Methods**: `void checkConflict(UUID resourceId, UUID excludeId, LocalDateTime startAt, LocalDateTime endAt)`
- **処理**: そのリソースの `PENDING` と `APPROVED` の予約を全件取得し、メモリ上で `ResourceService.overlaps`（半開区間、隣接は非重複）で判定する。呼び出しのたびに全件を読む

### ReservationRepository
- **Methods**: `findByResource_IdAndStatusIn`、`findByResource_IdInAndStatusIn`、`@Query` で `JOIN FETCH` する `findByRequesterIdFetch` など

## Data Models

### Reservation（テーブル `reservations`）
- **Fields**: `id`（UUID）、`resource`（必須、LAZY）、`requester`（必須、LAZY）、`startAt`、`endAt`（必須、`end_at > start_at` の CHECK）、`purpose`（必須、255 文字）、`attendeesCount`（null 可）、`status`（必須、`DRAFT` / `PENDING` / `APPROVED` / `REJECTED` / `CANCELLED` の CHECK）、`createdAt`、`updatedAt`
- **Relationships**: `Resource` と `User` に多対 1。`ApprovalStep` が `Reservation` を参照
- **制約**: 時間帯の重複を防ぐ DB の制約はなく、アプリ層（Service とリソース行の悲観ロック）で担保する。インデックスは `resource_id`、`requester_id`、`status` の 3 本
- **繰り返しに関するカラム**: なし（本課題で追加する）
