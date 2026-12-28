# System Architecture

## System Overview

モノレポ構成。`frontend/`（Next.js 15 App Router、BFF を兼ねる）が Server Actions 経由で `backend/`（Spring Boot 4.0、4 レイヤー）の REST API を呼ぶ。バックエンドは PostgreSQL に JPA で接続し、スキーマは Flyway で管理する。認証は Cognito と Better Auth、API 側は OAuth2 Resource Server。

## Architecture Diagram

```mermaid
flowchart TB
  subgraph FE[frontend]
    PAGE[resources/page.tsx Server Component]
    FORM[ResourceFilterForm Client Component]
    ACT[server/actions/resources.ts]
  end
  subgraph BE[backend]
    CTRL[presentation ResourceController]
    SVC[application ResourceService]
    REPO[domain ResourceRepository]
  end
  DB[(PostgreSQL)]
  FORM -->|URL searchParams| PAGE
  PAGE --> ACT
  ACT -->|GET /api/resources| CTRL
  CTRL --> SVC
  SVC --> REPO
  REPO --> DB
```

## Component Descriptions

### ResourceFilterForm（フロントエンド）
- **Purpose**: カテゴリと `from` / `to` の入力を受け、`/resources?...` へ遷移する。
- **Dependencies**: `next/navigation`、shadcn/ui の `Input` / `Select` / `Button`。
- **Type**: Application

### resources/page.tsx（フロントエンド）
- **Purpose**: `searchParams` を読み、`listResourcesAction` でデータを取得してカードを描画する。`PaginationNav` に `searchParams` 全体を `query` として渡す。
- **Type**: Application

### ResourceController / ResourceService / ResourceRepository（バックエンド）
- **Purpose**: 一覧は Controller が `category`・`from`・`to`・`pageable` を受け、`from` と `to` の片方だけの指定を 400 にする。Service が一覧の分岐を担う。
- **Type**: Application

## Data Flow

```mermaid
sequenceDiagram
  participant B as ブラウザ
  participant P as page.tsx
  participant A as resources.ts
  participant C as ResourceController
  participant S as ResourceService
  participant R as ResourceRepository
  B->>P: GET /resources?category=ROOM
  P->>A: listResourcesAction
  A->>C: GET /api/resources?category=ROOM
  C->>S: list(category, from, to, isAdmin, pageable)
  alt from と to が両方ある
    S->>R: 候補を全件取得して Java で空きを判定し、手動でページ分割
  else それ以外
    S->>R: Spring Data のページネーション付きクエリ
  end
  R-->>S: リソース
  S-->>C: Page of ResourceResponse
  C-->>A: JSON
  A-->>P: 検証済みデータ
  P-->>B: HTML
```

## Integration Points

- **External APIs**: なし（ブラウザからバックエンドを直接呼ばず、Server Actions 経由）。
- **Databases**: PostgreSQL（本番）、H2 の PostgreSQL モード（テスト）。
- **Third-party Services**: Cognito（認証）。

## Infrastructure Components

- **CDK Stacks**: 該当なし（リポジトリ内に確認できていない）。
- **Deployment Model**: 今回の解析範囲では未確認。`.devcontainer/docker-compose.yml` がローカル用のサービスを起動する。
- **Networking**: 該当なし。
