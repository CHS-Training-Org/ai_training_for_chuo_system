# API Documentation

## REST APIs

| Method | Path | 権限 |
|---|---|---|
| GET | `/api/resources` | 全ロール |
| POST | `/api/resources` | ADMIN |
| GET | `/api/resources/{id}` | 全ロール |
| PUT | `/api/resources/{id}` | ADMIN |
| PATCH | `/api/resources/{id}/status` | ADMIN |
| GET | `/api/resources/{id}/availability` | 全ロール |
| GET / POST | `/api/reservations` | 全ロール |
| GET / PUT | `/api/reservations/{id}` | 全ロール |
| POST | `/api/reservations/{id}/cancel` | 全ロール |
| GET | `/api/approvals/pending` | APPROVER / ADMIN |
| POST | `/api/approvals/{stepId}/approve`・`/reject` | APPROVER / ADMIN |
| GET | `/api/users`・`/api/departments` | 認証済み |
| GET | `/api/users/me` | 認証済み |
| POST | `/api/auth/signout` | 認証済み |

### リソース一覧（本課題の対象）

- **Method**: GET
- **Path**: `/api/resources`
- **Request**: `category`（任意）、`from` / `to`（任意・同時指定必須、片方のみは 400 `VALIDATION_ERROR`）、`page`、`size`（既定 20）
- **Response**: `Page<ResourceResponse>`（`content`、`totalElements`、`totalPages`、`number`、`size`、`first`、`last`）
- **挙動**: ADMIN は無効リソースを含む。from/to 指定時は占有予約のあるリソースを除外

## Internal APIs

### ResourceService

- `Page<ResourceResponse> list(ResourceCategory category, LocalDateTime from, LocalDateTime to, boolean isAdmin, Pageable pageable)`

## Data Models

### Resource（`resources` テーブル）

- **Fields**: `id` UUID、`name` VARCHAR(100) NOT NULL、`category` VARCHAR(20)、`capacity` INTEGER、`location` VARCHAR(200)、`requires_approval` BOOLEAN、`is_active` BOOLEAN、`description` TEXT（NULL 可）、`created_at` TIMESTAMP
- **Relationships**: `reservations.resource_id` から参照される
