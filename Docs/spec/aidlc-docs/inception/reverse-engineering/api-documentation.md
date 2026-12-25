# API Documentation

## REST APIs（本課題の対象。全体は docs-next/docs/spec/api-spec.md）
### リソース一覧
- **Method / Path**: GET /api/resources
- **Purpose**: ロール別の一覧（ADMIN は inactive を含む）
- **Request**: `category`, `from`, `to`（from/to は同時指定必須）, `page`, `size`（既定 20）
- **Response**: Page of ResourceResponse
- **keyword パラメータ**: 未実装

## Internal APIs
- `ResourceService.list(ResourceCategory, LocalDateTime from, LocalDateTime to, boolean isAdmin, Pageable)` -> `Page<ResourceResponse>`
- `ResourceRepository`: `findAll` / `findByCategory` / `findByIsActiveTrue` / `findByCategoryAndIsActiveTrue`

## Data Models
### Resource
- id, name, category, capacity, location, requiresApproval, isActive, description, createdAt
