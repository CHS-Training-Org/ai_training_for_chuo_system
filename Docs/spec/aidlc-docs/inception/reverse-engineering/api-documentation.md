# API Documentation

権威定義は `docs-next/docs/spec/api-spec.md`。ここでは今回関係する範囲だけを記す。

## GET /api/resources

- **認可**：全ロール（認証必須、DB 未登録ユーザーは 401）。ADMIN は無効リソースも含む
- **Request**：`category`、`from`、`to`（同時指定必須）、`page`、`size`（デフォルト 20）
- **Response**：`content`、`totalElements`、`totalPages`、`number`、`size`、`first`、`last`
- **`keyword`**：未定義

## その他のリソース API

`POST /api/resources`、`GET/PUT /api/resources/{id}`、`PATCH /api/resources/{id}/status`、`GET /api/resources/{id}/availability`

## Internal APIs

- `ResourceService.list(category, from, to, isAdmin, pageable)`
- `listResourcesAction({ category, from, to, page, size })`：`/resources`、`/reservations/new`、`/admin/resources` の 3 画面が利用

## Data Models

`Resource`：`id`、`name`（NOT NULL、100 文字）、`category`、`capacity`、`location`、`requiresApproval`、`isActive`、`description`（TEXT、**NULL 可**）、`createdAt`
