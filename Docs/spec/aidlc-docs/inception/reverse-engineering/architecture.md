# System Architecture

## System Overview
モノレポ。frontend（Next.js App Router、Server Actions が BFF）が backend（Spring Boot、4 レイヤー）の REST API を呼ぶ。DB は PostgreSQL（テストは H2）、マイグレーションは Flyway。認証は Cognito（JWT）。

## Architecture Diagram (text)
```
+---------------+   searchParams   +-------------------+
| /resources    | ---------------> | listResourcesAct. |
| page.tsx (RSC)|                  | (Server Action)   |
+---------------+                  +-------------------+
        ^                                    |
        | URL 更新                           | GET /api/resources
+---------------+                            v
| ResourceFilter|                  +-------------------+
| Form (client) |                  | ResourceController|
+---------------+                  +-------------------+
                                             |
                                             v
                                   +-------------------+
                                   | ResourceService   |
                                   +-------------------+
                                             |
                                             v
                                   +-------------------+
                                   | ResourceRepository|
                                   | (Spring Data JPA) |
                                   +-------------------+
                                             |
                                             v
                                   +-------------------+
                                   | PostgreSQL        |
                                   | resources table   |
                                   +-------------------+
```

## Component Descriptions
### ResourceController（presentation）
- **Purpose**: `GET /api/resources` ほか。`category`・`from`・`to`・`pageable` を受ける。`from`/`to` の片方のみは `ValidationException`（400）。
- **Dependencies**: ResourceService、`@CurrentUser`
- **Type**: Application

### ResourceService（application）
- **Purpose**: ロール別一覧。`from`/`to` なしは Repository のページネーション、ありは全候補取得後に Java で占有を除外して手動ページネーション。
- **Dependencies**: ResourceRepository、ReservationRepository
- **Type**: Application

### ResourceRepository（domain）
- **Purpose**: 派生クエリ `findByCategory...` / `findByIsActiveTrue...` を、ページ有り・無し、カテゴリ指定、ADMIN 用・非 ADMIN 用の組み合わせで 6 本持つ（全件は JpaRepository の findAll）。検索条件の組み合わせごとにメソッドが増える構造。
- **Type**: Application

### ResourceFilterForm / page.tsx / resources.ts（frontend）
- **Purpose**: フォーム送信で searchParams を組み立て、サーバーコンポーネントが `listResourcesAction` を呼ぶ。`PaginationNav` には `params` 全体を `query` として渡すため、新しい searchParams はページ送りで自動的に引き継がれる。

## Data Flow
絞り込み送信 → `router.push("/resources?...")` → page.tsx が searchParams を読む → `listResourcesAction` → `GET /api/resources` → Service → Repository → `Page<ResourceResponse>` → カード表示。

## Integration Points
- **External APIs**: なし（Cognito は認証のみ）
- **Databases**: PostgreSQL（`resources`、`reservations` ほか）

## Infrastructure Components
今回の課題では変更なし（DevContainer + Docker Compose、CI は `ci-backend.yml` / `ci-frontend.yml`）。
