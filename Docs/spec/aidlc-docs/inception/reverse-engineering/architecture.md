# System Architecture

## System Overview
Next.js（UI + BFF）と Spring Boot（REST API）と PostgreSQL のモノレポ。認証は Cognito（ローカルは cognito-local）。

## Architecture Diagram
```mermaid
flowchart LR
    B[Browser] --> FE[Next.js BFF]
    FE -->|JWT| BE[Spring Boot API]
    BE --> DB[(PostgreSQL)]
    FE --> C[Cognito]
```
Text: Browser -> Next.js -> Spring Boot -> PostgreSQL。認証は Next.js が Cognito と連携し、API は JWT を検証する。

## Component Descriptions
- **frontend**（Application）: App Router の画面と Server Actions。backend に依存
- **backend**（Application）: presentation / application / domain / infrastructure の 4 レイヤー。PostgreSQL に依存

## Data Flow（リソース一覧）
```mermaid
sequenceDiagram
    participant F as ResourceFilterForm
    participant P as resources/page.tsx
    participant A as listResourcesAction
    participant C as ResourceController
    participant S as ResourceService
    F->>P: URL searchParams
    P->>A: category, from, to, page
    A->>C: GET /api/resources
    C->>S: list
    S-->>P: Page of ResourceResponse
```
Text: フォームが URL を更新し、page.tsx が Server Action 経由で API を呼ぶ。

## Integration Points
- **External APIs**: なし（本課題の範囲）
- **Databases**: PostgreSQL 16
- **Third-party Services**: Cognito

## Infrastructure Components
- IaC（CDK / Terraform）はリポジトリで確認できない。ローカルは `.devcontainer/docker-compose.yml`
