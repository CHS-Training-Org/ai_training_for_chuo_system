# API Documentation

## REST APIs

### GET /api/resources
- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: リソース一覧（全ロール・認証必須）。ADMIN は `is_active = false` も含む
- **Request**: クエリ `category`（任意）、`from`/`to`（任意・同時指定必須。片方のみは 400 `VALIDATION_ERROR`）、`page`/`size`（デフォルト size=20）。`keyword` は未実装
- **Response**: `Page<ResourceResponse>`（`content`/`totalElements`/`totalPages`/`number`/`size`/`first`/`last`）

### その他
- `POST /api/resources`（ADMIN）、`GET /api/resources/{id}`、`PUT /api/resources/{id}`（ADMIN）、`PATCH /api/resources/{id}/status`（ADMIN）、`GET /api/resources/{id}/availability`

## Internal APIs

### ResourceService
- **Methods**: `list(category, from, to, isAdmin, pageable)`、`get`、`create`、`update`、`changeStatus`、`availability`、`static overlaps`
- **Return Types**: `Page<ResourceResponse>` ほか

### ResourceRepository
- **Methods**: 派生クエリ 6 本と `findByIdForUpdate`（悲観ロック）

## Data Models

### Resource（`resources` テーブル）
- **Fields**: `id` UUID、`name` VARCHAR(100) NOT NULL、`category`（ROOM/EQUIPMENT/VEHICLE）、`capacity`、`location`、`requires_approval`、`is_active`、`description` TEXT（null 可）、`created_at`
- **Relationships**: `reservations.resource_id` から参照される
- **Validation**: `category` に CHECK 制約。検索対象の `name`/`description` に専用インデックスはない
