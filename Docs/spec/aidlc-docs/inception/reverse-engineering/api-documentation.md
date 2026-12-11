# API Documentation

## REST APIs

### GET /api/resources

- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: リソース一覧（全ロール・認証必須。ADMIN は `is_active = false` も含む）
- **Request**: クエリ `category`（任意）、`from` / `to`（任意・同時指定必須。片方のみは 400 `VALIDATION_ERROR`）、`page`、`size`（既定 20）
- **Response**: `Page<ResourceResponse>`（`content`、`totalElements`、`totalPages`、`number`、`size`、`first`、`last`）
- **現状**: `keyword` パラメータは存在しない

## Internal APIs

### ResourceService

- **Methods**: `list(ResourceCategory, LocalDateTime, LocalDateTime, boolean isAdmin, Pageable)`
- **備考**: ユニットテスト（`ResourceServiceTest`）が上記シグネチャで直接呼んでいる。引数を増やすと既存テストの呼び出しの更新が必要になる

### ResourceRepository

- **Methods**: `findByIsActiveTrue(Pageable)`、`findByIsActiveTrue()`、`findByCategoryAndIsActiveTrue(...)` 2 形式、`findByCategory(...)` 2 形式、`findAll(...)`（JpaRepository）

## Data Models

### Resource

- **Fields**: `id`(UUID)、`name`(varchar 100、必須)、`category`(ROOM/EQUIPMENT/VEHICLE)、`capacity`、`location`、`requiresApproval`、`isActive`、`description`(TEXT、null 可)、`createdAt`
- **Relationships**: Reservation から参照される
- **Validation**: DTO 側（`CreateResourceRequest` 等）で検証
