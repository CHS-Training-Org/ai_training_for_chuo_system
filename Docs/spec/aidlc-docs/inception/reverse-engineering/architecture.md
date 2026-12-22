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
- **Responsibilities**: `src/app`（ページ）、`src/server/actions`（BFF 層）、`src/lib`（型・api-client・認証・入力スキーマ）
- **Dependencies**: backend（`BACKEND_URL`）、Cognito
- **Type**: Application

### docs-next（`docs-next/`）
- **Purpose**: Docusaurus のドキュメントサイト
- **Type**: Documentation

## Data Flow

予約申請（`POST /api/reservations`）の経路:

```mermaid
sequenceDiagram
    participant F as ReservationForm
    participant A as createReservationAction
    participant C as ReservationController
    participant S as ReservationService
    participant R as ResourceRepository
    participant V as ReservationRepository
    participant P as ApprovalService
    F->>A: resourceId startAt endAt purpose attendeesCount
    A->>C: POST /api/reservations Bearer JWT
    C->>S: create req requester
    S->>R: findByIdForUpdate リソース行を悲観ロック
    S->>S: endAt が startAt より後か検証
    S->>V: findByResource_IdAndStatusIn PENDING と APPROVED を全件取得
    S->>S: メモリ上で重複判定 重複なら 409
    S->>V: save 予約 1 件
    S->>P: createInitialStep requires_approval が true のとき
    S-->>C: ReservationResponse 1 件
    C-->>A: 201 Created JSON 1 件
    A-->>F: 一覧画面へ遷移
```

全体が、`ReservationService` のクラスレベルの `@Transactional` による 1 トランザクション。途中で例外が出れば、全体がロールバックされる。

## Integration Points

- **External APIs**: なし（Cognito のみ。ローカルは cognito-local）
- **Databases**: PostgreSQL（本番・開発）、H2（BE テスト。Flyway は無効で、`ddl-auto: create-drop`）
- **Third-party Services**: Cognito、localstack（devcontainer 上に存在）

## Infrastructure Components

- **Deployment Model**: devcontainer（Docker Compose）。サービスは frontend、postgres、localstack、cognito-local、docs。BE はコンテナではなく作業コンテナ内で `bootRun`。
- **CDK Stacks**: なし
