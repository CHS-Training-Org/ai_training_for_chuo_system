# System Architecture

## System Overview
Next.js（BFF + UI）が Server Actions 経由で Spring Boot の REST API を呼ぶ。BE は domain / application / presentation / infrastructure の 4 層。認証は Cognito の JWT、BE は OAuth2 Resource Server で検証し、`custom:role` を `ROLE_*` に変換する。

## Architecture Diagram

```mermaid
flowchart LR
    Page["Server Component - page.tsx"] --> Action["Server Action - server/actions/*.ts"]
    Action -->|"createApiClient + JWT"| Ctrl["Controller - PreAuthorize"]
    Ctrl --> Svc["Service"]
    Svc --> Repo["Repository - Spring Data JPA"]
    Repo --> DB[("PostgreSQL")]
```

## Component Descriptions
### SecurityConfig
- **Purpose**: `/api/**` は認証必須。`@EnableMethodSecurity` により、Controller の `@PreAuthorize("hasRole('ADMIN')")` で ADMIN 限定にする（例：`UserController.list`、`ResourceController` の更新系）
- **Errors**: 権限不足は `RestAccessDeniedHandler` が `403`（`code: FORBIDDEN`）を返す
### ReservationRepository
- **Purpose**: 予約の取得。派生クエリ（`findByResource_IdInAndStatusIn` など）と、`@Query` の JPQL（`JOIN FETCH` 付きのページング）がある。**集計クエリ（GROUP BY）は無い**
### AdminLayout（`frontend/src/app/(authenticated)/admin/layout.tsx`）
- **Purpose**: `/admin/*` の ADMIN ガード。ADMIN 以外は 403 画面を表示する（サインインへのリダイレクトではない）
### nav-items.ts
- **Purpose**: ロール別のサイドナビ（ADMIN のみ：リソース管理・ユーザー管理）。純関数で単体テストあり

## Data Flow
ADMIN 限定 API の既存例：`GET /api/users`（`@PreAuthorize`）→ FE は `listUsersAction` → 403 は `ApiClientError(code='FORBIDDEN')` としてスロー。

## Integration Points
- **Databases**: PostgreSQL 16（本番・ローカル）、H2（テスト、`MODE=PostgreSQL`、`ddl-auto: create-drop`）
- **API ドキュメント**: Springdoc（`OpenApiConfig`、`/v3/api-docs`・`/swagger-ui.html`）。Controller を追加すれば自動で反映される
