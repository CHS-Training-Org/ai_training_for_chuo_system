# API Documentation

## REST APIs
### GET /api/resources
- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: リソース一覧（全ロール・認証必須。ADMIN は inactive 含む）
- **Request**: `category`（ROOM/EQUIPMENT/VEHICLE）、`from`・`to`（同時指定必須。片方のみは 400 `VALIDATION_ERROR`）、`page`、`size`（デフォルト 20）。`keyword` は未実装
- **Response**: `Page<ResourceResponse>`（`id, name, category, capacity, location, requiresApproval, isActive, description, createdAt`）

## Internal APIs
### ResourceService.list
- **Methods**: `list(ResourceCategory category, LocalDateTime from, LocalDateTime to, boolean isAdmin, Pageable pageable)`
- **Return Types**: `Page<ResourceResponse>`
- 呼び出し元: `ResourceController.list`、`ResourceServiceTest`

## Data Models
### resources テーブル（`V001__create_initial_schema.sql`）
- **Fields**: `id UUID`、`name VARCHAR(100) NOT NULL`、`category VARCHAR(20)`、`capacity`、`location`、`requires_approval`、`is_active`、`description TEXT`（NULL 可）、`created_at`
- **Validation**: `category` は CHECK 制約（ROOM/EQUIPMENT/VEHICLE）
- 全文検索用のインデックスなし
