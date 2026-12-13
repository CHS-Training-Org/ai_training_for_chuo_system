# System Architecture

## System Overview

Next.js（App Router）が画面と BFF を担い、Server Actions から Spring Boot の REST API を呼ぶ。バックエンドは 4 レイヤー（presentation / application / domain / infrastructure）で、PostgreSQL に JPA で永続化する。認証は Cognito の JWT を OAuth2 Resource Server で検証する。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["ブラウザ"]
    Next["Next.js BFF"]
    Ctrl["presentation Controller"]
    Svc["application Service"]
    Repo["domain Repository"]
    DB[("PostgreSQL")]
    Cognito["Cognito"]
    Browser --> Next
    Next --> Ctrl
    Ctrl --> Svc
    Svc --> Repo
    Repo --> DB
    Next --> Cognito
    Ctrl -.->|JWT 検証| Cognito
```

テキスト表現：ブラウザ → Next.js BFF → Controller → Service → Repository → PostgreSQL。認証は Cognito。

## Component Descriptions

### presentation

- **Purpose**: REST エンドポイント、DTO、例外ハンドリング
- **Dependencies**: application
- **Type**: Application

### application

- **Purpose**: ユースケース Service、業務例外
- **Dependencies**: domain
- **Type**: Application

### domain

- **Purpose**: JPA エンティティと Spring Data リポジトリのインターフェース
- **Type**: Model

### infrastructure

- **Purpose**: セキュリティ設定、OpenAPI、ログ設定
- **Type**: Infrastructure

## Data Flow（リソース一覧）

```mermaid
sequenceDiagram
    participant U as ブラウザ
    participant P as resources/page.tsx
    participant A as listResourcesAction
    participant C as ResourceController
    participant S as ResourceService
    participant R as ResourceRepository
    U->>P: GET /resources?category&from&to&page
    P->>A: listResourcesAction(params)
    A->>C: GET /api/resources
    C->>S: list(category, from, to, isAdmin, pageable)
    alt from/to あり
        S->>R: 候補を全件取得
        S->>S: 占有予約を Java で除外し手動ページング
    else from/to なし
        S->>R: ページング付きで取得
    end
    S-->>C: Page of ResourceResponse
    C-->>A: JSON
    A-->>P: 一覧
```

## Integration Points

- **External APIs**: なし
- **Databases**: PostgreSQL（本番・ローカル）、H2 PostgreSQL モード（テスト）
- **Third-party Services**: Amazon Cognito（ローカルは cognito-local）

## Infrastructure Components

- **Deployment Model**: DevContainer + Docker Compose（ローカル）。IaC はリポジトリ内に無い
- **CI**: GitHub Actions（`ci-backend.yml` / `ci-frontend.yml`）
