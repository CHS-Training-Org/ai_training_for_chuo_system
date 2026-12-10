# API Documentation

## REST APIs
### リソース一覧
- **Method**: GET
- **Path**: /api/resources
- **Purpose**: リソース一覧（全ロール・認証必須。ADMIN は inactive 含む）
- **Request**: クエリ `category`（任意）, `from`, `to`（任意・両方指定時のみ空き判定）, `page`, `size`（既定 20）
- **Response**: `Page<ResourceResponse>`

## Internal APIs
### ResourceService.list(category, from, to, isAdmin, pageable)
- **Methods**: 本課題で `keyword` 引数追加が候補
- **Parameters**: 上記
- **Return Types**: `Page<ResourceResponse>`

## Data Models
### Resource
- **Fields**: id, name, description, category, isActive ほか（`domain/Resource.java` 参照）
