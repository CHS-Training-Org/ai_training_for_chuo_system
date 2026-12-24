# System Architecture

## System Overview

Next.js（BFF + UI）と Spring Boot（4 レイヤー）の 2 層構成。DB は PostgreSQL、マイグレーションは Flyway。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["ブラウザ"] --> Next["frontend: Next.js"]
    Next --> Api["backend: Spring Boot"]
    Api --> Db["PostgreSQL"]
    Next --> Cognito["cognito-local / Cognito"]
    Api --> Cognito
```

テキスト代替：ブラウザ → Next.js → Spring Boot → PostgreSQL。認証は両層が Cognito（ローカルは cognito-local）を参照する。

## Component Descriptions

- **frontend**（Application）：画面、Server Actions、認証セッション
- **backend**（Application）：REST API、業務ロジック、認可
  - `presentation`：Controller・DTO
  - `application`：Service
  - `domain`：エンティティ・Repository
  - `infrastructure`：セキュリティ・設定

## Data Flow（リソース一覧）

```mermaid
sequenceDiagram
    participant F as ResourceFilterForm
    participant P as ResourcesPage
    participant A as listResourcesAction
    participant C as ResourceController
    participant S as ResourceService
    participant R as Repository
    F->>P: URL の searchParams を更新
    P->>A: category, from, to, page
    A->>C: GET /api/resources
    C->>S: list
    S->>R: 条件に応じたメソッドを呼ぶ
    R-->>S: Resource
    S-->>P: ページ形式の ResourceResponse
```

## Integration Points

- **Databases**：PostgreSQL（テストは H2 の PostgreSQL 互換モード）
- **Third-party Services**：Amazon Cognito

## Infrastructure Components

リポジトリ直下に CDK / Terraform のディレクトリは見当たらない（サブディレクトリは網羅的に調べていない）。ローカル環境は `.devcontainer/docker-compose.yml`。
