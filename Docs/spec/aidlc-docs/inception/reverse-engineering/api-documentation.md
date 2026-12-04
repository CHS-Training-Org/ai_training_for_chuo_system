# API Documentation

## REST APIs

### リソース一覧（本課題の対象）
- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: リソース一覧。全ロール・認証必須。ADMIN は `is_active = false` も含む
- **Request**: クエリ `category`（任意）、`from`（任意）、`to`（任意）、`page`、`size`（デフォルト 20）。`from` と `to` は同時指定。片方のみは 400（`VALIDATION_ERROR`）。`keyword` は未実装
- **Response**: `Page<ResourceResponse>`（`content`、`totalElements`、`totalPages`、`number`、`first`、`last` など）

### その他のリソース API
- `POST /api/resources`（ADMIN のみ、201）
- `GET /api/resources/{id}`（全ロール、存在しなければ 404）
- `PUT /api/resources/{id}`（ADMIN のみ）
- `PATCH /api/resources/{id}/status`（ADMIN のみ）
- `GET /api/resources/{id}/availability?from&to`（全ロール、両方必須）

## Internal APIs

### ResourceService
- **Methods**: `list(category, from, to, isAdmin, pageable)`、`get(id)`、`create(req)`、`update(id, req)`、`changeStatus(id, isActive)`、`availability(id, from, to)`、`static overlaps(...)`
- **Return Types**: `Page<ResourceResponse>`、`ResourceResponse`、`List<OccupiedSlot>`

### ResourceRepository
- **Methods**: `findByIsActiveTrue(Pageable)`、`findByIsActiveTrue()`、`findByCategoryAndIsActiveTrue(category[, Pageable])`、`findByCategory(category[, Pageable])`、`findByIdForUpdate(id)`、ほか `JpaRepository` 標準

## Data Models

### Resource（`resources` テーブル）
- **Fields**: `id`（UUID）、`name`（100 文字、必須）、`category`（`ROOM` / `EQUIPMENT` / `VEHICLE`）、`capacity`（null 可）、`location`（200 文字、null 可）、`requiresApproval`、`isActive`、`description`（TEXT、null 可）、`createdAt`
- **Relationships**: `Reservation` が `resource_id` で参照する
- **Validation**: カテゴリは DB の CHECK 制約。`ddl-auto: validate` のため、エンティティと `V001` の整合が必要

### ResourceResponse（9 フィールド）
- `id`、`name`、`category`、`capacity`、`location`、`requiresApproval`、`isActive`、`description`、`createdAt`。フロントエンドの `ResourceResponseSchema` と同じ
