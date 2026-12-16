# System Architecture

## System Overview

Next.js 15（App Router）の BFF とフロントエンド、Spring Boot 4.0 の REST API、PostgreSQL の 3 層。認証は Better Auth と Cognito（ローカルは cognito-local）で、BE は JWT を検証する Resource Server。BE は domain / application / presentation / infrastructure の 4 レイヤー。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["ブラウザ"]
    FE["Next.js Server Component と Server Action"]
    BE["Spring Boot REST API"]
    DB[("PostgreSQL")]
    Cognito["Cognito または cognito-local"]
    Browser --> FE
    FE -->|"Bearer JWT"| BE
    BE --> DB
    BE -.->|"JWK 取得"| Cognito
    FE -.->|"認証"| Cognito
```

テキスト代替: ブラウザ → Next.js（Server Action が Bearer JWT を付与）→ Spring Boot → PostgreSQL。BE は Cognito の JWK で JWT を検証する。

## Component Descriptions

### backend（`backend/`）
- **Purpose**: 業務ロジックと REST API
- **Responsibilities**: 4 レイヤー（domain: Entity と Repository、application: Service と例外、presentation: Controller・DTO・例外ハンドラ、infrastructure: 設定とセキュリティ）
- **Dependencies**: PostgreSQL、Cognito の JWK エンドポイント
- **Type**: Application

### frontend（`frontend/`）
- **Purpose**: UI と BFF
- **Responsibilities**: `src/app`（ページ）、`src/server/actions`（BFF 層）、`src/lib`（型・api-client・認証）
- **Dependencies**: backend（`BACKEND_URL`）、Cognito
- **Type**: Application

### docs-next（`docs-next/`）
- **Purpose**: Docusaurus のドキュメントサイト
- **Type**: Documentation

## Data Flow

リソース一覧の経路:

```mermaid
sequenceDiagram
    participant P as page.tsx
    participant A as listResourcesAction
    participant C as ResourceController
    participant S as ResourceService
    participant R as ResourceRepository
    P->>A: category from to page
    A->>C: GET /api/resources Bearer JWT
    C->>S: list category from to isAdmin pageable
    S->>R: 派生クエリで取得
    R-->>S: Resource
    S-->>C: Page of ResourceResponse
    C-->>A: JSON
    A-->>P: ページ
```

from と to がある場合、Service は全候補を取得し、予約と突き合わせて Java 側で占有分を除外し、`PageImpl` で手動ページングする。

## Integration Points

- **External APIs**: なし（Cognito のみ。ローカルは cognito-local）
- **Databases**: PostgreSQL（本番・開発）、H2（BE テスト）
- **Third-party Services**: Cognito、localstack（devcontainer 上に存在）

## Infrastructure Components

- **Deployment Model**: devcontainer（Docker Compose）。サービスは frontend、postgres、localstack、cognito-local、docs。BE はコンテナではなく作業コンテナ内で `bootRun`。
- **CDK Stacks**: なし
