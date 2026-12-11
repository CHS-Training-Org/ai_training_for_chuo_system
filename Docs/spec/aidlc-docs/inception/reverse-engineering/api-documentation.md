# API Documentation

## REST APIs
### リソース一覧
- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: リソース一覧（全ロール、ADMIN は inactive 含む）
- **Request**: `category`（任意, enum）, `from`/`to`（任意, ISO LocalDateTime, 同時指定必須）, `page`, `size`（既定 20）。`keyword` は未対応
- **Response**: `Page<ResourceResponse>`
- **Errors**: `from`/`to` の片方のみ指定は `ValidationException`

## Data Models
### Resource
- **Fields**: id, name(100), category, capacity, location, requiresApproval, isActive, description(TEXT, null 可), createdAt
- **Validation**: category は ROOM/EQUIPMENT/VEHICLE の CHECK 制約
