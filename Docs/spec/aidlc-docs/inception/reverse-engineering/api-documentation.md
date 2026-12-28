# API Documentation

> 範囲：リソース一覧に関係する API。ほかのエンドポイントは `docs-next/docs/spec/api-spec.md` を参照する。

## REST APIs

### リソース一覧
- **Method**: GET
- **Path**: `/api/resources`
- **Purpose**: ロール別のリソース一覧。ADMIN は無効なリソースも含む。
- **Request**: クエリ `category`（任意、`ROOM` / `EQUIPMENT` / `VEHICLE`）、`from`・`to`（任意、同時指定必須。片方だけなら 400 `VALIDATION_ERROR`）、`page`・`size`（デフォルト `size=20`）。`keyword` は存在しない。
- **Response**: `Page<ResourceResponse>`（`content`・`totalElements`・`totalPages`・`number`・`size`・`first`・`last`）。

### 関連（変更対象外）
- `POST /api/resources`、`PUT /api/resources/{id}`、`PATCH /api/resources/{id}/status`（ADMIN のみ）
- `GET /api/resources/{id}`、`GET /api/resources/{id}/availability`

## Internal APIs

### ResourceService.list
- **Methods**: `list(category, from, to, isAdmin, pageable)`
- **Parameters**: 上記のとおり。`isAdmin` は Controller がロールから算出する。
- **Return Types**: `Page<ResourceResponse>`
- **挙動**: `from` と `to` が両方 null でなければ `listWithAvailabilityFilter`（候補を全件取得し、`PENDING` / `APPROVED` と重なる ID を Java で除外し、手動でページ分割）。それ以外は `listPaginated`（Spring Data のページネーション）。

### ResourceRepository
- **Methods**: `findByIsActiveTrue`（ページあり・なし）、`findByCategoryAndIsActiveTrue`（同）、`findByCategory`（同）、`findAll`（継承）、`findByIdForUpdate`。
- **補足**: ロールとカテゴリ有無とページ有無の組み合わせごとにメソッドがあり、検索条件を足すと組み合わせが増える。

## Data Models

### Resource（テーブル `resources`）
- **Fields**: `id`（UUID）、`name`（必須、100）、`category`（必須、20）、`capacity`（null 可）、`location`（200、null 可）、`requires_approval`、`is_active`、`description`（TEXT、null 可）、`created_at`。
- **Relationships**: `reservations.resource_id` が参照する。
- **Validation**: `category` は DB の CHECK 制約で 3 値に限る。
