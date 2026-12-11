# System Architecture

## System Overview

モノレポ構成。`frontend/`（Next.js 15 App Router、BFF を兼ねる）が `backend/`（Spring Boot、4 レイヤー）の REST API を呼ぶ。DB は PostgreSQL（テストは H2）。認証は Cognito の JWT を BE が検証する。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["Browser"] --> Page["resources/page.tsx (Server Component)"]
    Browser --> Form["ResourceFilterForm.tsx (Client)"]
    Form -->|"router.push(/resources?...)"| Page
    Page --> Action["listResourcesAction (Server Action)"]
    Action -->|"GET /api/resources"| Controller["ResourceController"]
    Controller --> Service["ResourceService"]
    Service --> Repo["ResourceRepository (Spring Data JPA)"]
    Service --> RRepo["ReservationRepository"]
    Repo --> DB[("PostgreSQL")]
    RRepo --> DB
```

## Component Descriptions

### ResourceController（presentation）

- **Purpose**: `GET /api/resources` ほか。`from` / `to` の同時指定を検証し、`isAdmin` を算出して Service に渡す
- **Dependencies**: ResourceService
- **Type**: Application

### ResourceService（application）

- **Purpose**: ロール別一覧。`from` / `to` ありは全候補を取得して Java で占有判定し、手動ページネーション。なしは Repository のページネーションを使う
- **Dependencies**: ResourceRepository、ReservationRepository
- **Type**: Application

### ResourceRepository（domain、JpaRepository）

- **Purpose**: 派生クエリ（`findByCategory`、`findByIsActiveTrue` 等）を、ページネーション有りと無しの両形式で持つ。カテゴリ（有/無）× ロール（ADMIN/非 ADMIN）× ページ有無で 8 メソッドに近い組み合わせになっている
- **Type**: Application

## Data Flow（一覧取得）

1. ユーザーが「絞り込む」を押す。`ResourceFilterForm` が `category` / `from` / `to` を URL に載せて遷移する
2. `page.tsx` が `searchParams` を読み、`listResourcesAction` を呼ぶ
3. Server Action が `/resources` に GET し、`ResourceResponseSchema` で検証して返す
4. BE が上記の経路で絞り込み、`Page<ResourceResponse>` を返す

## Integration Points

- **Databases**: PostgreSQL（`resources`、`reservations` ほか）。マイグレーションは Flyway
- **Third-party Services**: Cognito（認証）。本課題は影響を受けない

## Infrastructure Components

devcontainer の Docker Compose（PostgreSQL、cognito-local、docs）。本課題でインフラ変更はない。
