# System Architecture

## System Overview

フロントエンド（Next.js App Router、BFF を兼ねる）とバックエンド（Spring Boot の 4 レイヤー構成）の 2 アプリケーション構成。データベースは PostgreSQL で、スキーマは Flyway で管理する。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["ブラウザ"]
    FE["frontend: Next.js 15 / React 19"]
    BE["backend: Spring Boot"]
    DB[("PostgreSQL")]
    Browser --> FE
    FE -->|"Server Actions から REST (Bearer JWT)"| BE
    BE --> DB
```

## Component Descriptions

### frontend
- **Purpose**: UI と BFF
- **Responsibilities**: ページ描画（Server Components 優先）、Server Actions による API 呼び出し、認証セッション（Better Auth + Cognito）
- **Dependencies**: backend の REST API
- **Type**: Application

### backend
- **Purpose**: 業務 API
- **Responsibilities**: 4 レイヤー（domain / application / presentation / infrastructure）。認可は Spring Security + OAuth2 Resource Server
- **Dependencies**: PostgreSQL
- **Type**: Application

## Data Flow

リソース詳細画面の空き状況表示（本課題の対象フロー）。

```mermaid
sequenceDiagram
    participant U as ブラウザ
    participant P as resources/[id]/page.tsx
    participant A as getAvailabilityAction
    participant C as ResourceController
    participant S as ResourceService
    U->>P: GET /resources/{id}
    P->>A: id, from, to
    A->>C: GET /api/resources/{id}/availability
    C->>S: availability(id, from, to)
    S-->>C: OccupiedSlot の一覧
    C-->>A: JSON
    A-->>P: AvailabilitySlot の配列
    P-->>U: HTML（空き状況リスト）
```

## Integration Points

- **External APIs**: なし（認証は Cognito。ローカルでは cognito-local）
- **Databases**: PostgreSQL（本番・開発）、H2（バックエンドテスト）
- **Third-party Services**: Cognito（認証）

## Infrastructure Components

- **Deployment Model**: ローカルは DevContainer + Docker Compose（`.devcontainer/`）
- **CI**: GitHub Actions（`ci-frontend.yml`、`ci-backend.yml`）
