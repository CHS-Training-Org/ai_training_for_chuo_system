# API Documentation

## REST APIs（本課題に関係するもの）
### ユーザー一覧（ADMIN 限定 API の例）
- **Method / Path**: GET `/api/users`
- **認可**: `@PreAuthorize("hasRole('ADMIN')")`。MEMBER / APPROVER は 403（`code: FORBIDDEN`）

### リソース一覧（期間指定の例）
- **Method / Path**: GET `/api/resources`
- **Request**: `from` / `to`（ISO LocalDateTime、同時指定必須。片方だけは 400 `VALIDATION_ERROR`）

### 統計 API
- `GET /api/statistics/resources` は**未実装**（本課題で新設）

## Data Models
### Reservation（`reservations`）
- **Fields**: id, resource_id, requester_id, start_at, end_at（`end_at > start_at` の CHECK 制約）, purpose, attendees_count, status, created_at, updated_at
- **Status**: DRAFT / PENDING / APPROVED / REJECTED / CANCELLED（集計対象は APPROVED）
### Resource（`resources`）
- **Fields**: id, name, category, capacity, location, requires_approval, is_active, description, created_at
