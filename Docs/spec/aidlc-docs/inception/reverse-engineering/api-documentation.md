# API Documentation

## REST APIs
### リソース一覧
- **Method**: GET
- **Path**: /api/resources
- **Purpose**: リソース一覧（認証必須・全ロール。ADMIN は inactive 含む）
- **Request**: `category`（任意）、`from` / `to`（同時指定必須、片方のみは ValidationException）、`page` / `size`（デフォルト 20）。`keyword` は未対応
- **Response**: `Page<ResourceResponse>`

### その他
- POST /api/resources（ADMIN）、GET /api/resources/{id}、PUT /api/resources/{id}（ADMIN）、PATCH /api/resources/{id}/status（ADMIN）、GET /api/resources/{id}/availability（`from` / `to` 必須）

## Internal APIs
### ResourceService
- **Methods**: `list(category, from, to, isAdmin, pageable)`、`get`、`create`、`update`、`changeStatus`、`availability`、`overlaps`（static）
- **Return Types**: `Page<ResourceResponse>` ほか

## Data Models
### Resource（resources テーブル）
- **Fields**: id, name, category, capacity, location, requires_approval, is_active, description, created_at
- **Relationships**: reservations.resource_id から参照
- **Validation**: category は ROOM / EQUIPMENT / VEHICLE（CHECK 制約）
