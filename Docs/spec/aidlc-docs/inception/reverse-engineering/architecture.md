# System Architecture

## System Overview
Next.js（BFF + UI）が Server Actions 経由で Spring Boot の REST API を呼ぶ 2 層構成。認証は Cognito（Better Auth）発行の JWT を BE が OAuth2 Resource Server として検証する。DB は PostgreSQL（Flyway で管理）。

## Architecture Diagram

```mermaid
flowchart LR
    Browser["ブラウザ"] --> Next["Next.js App Router / Server Actions"]
    Next -->|Bearer JWT| Spring["Spring Boot REST API"]
    Spring --> Db[("PostgreSQL")]
    Next --> Auth["Better Auth + Cognito"]
```

## Component Descriptions
### backend（4 レイヤー）
- **Purpose**: domain（Entity・Repository・Specification）/ application（Service）/ presentation（Controller・DTO・例外ハンドラ）/ infrastructure（Security・Config）
- **Dependencies**: PostgreSQL、JWK Set（認証）
- **Type**: Application
### frontend
- **Purpose**: `src/app`（ページ）/ `src/server/actions`（BFF）/ `src/lib/api-client.ts`（BE 呼び出し共通クライアント）
- **Type**: Application

## Data Flow
一覧系: ページ（Server Component）→ Server Action → `createApiClient(getToken)` → BE。`api-client.ts` は JSON 前提（`Content-Type: application/json`、`res.json()` + Zod）で、バイナリ・テキスト本文を返す経路は無い。

## Integration Points
- **External APIs**: Cognito（認証）
- **Databases**: PostgreSQL（H2 はテスト）
- **Third-party Services**: なし

## Infrastructure Components
- **Deployment Model**: DevContainer + Docker Compose（ローカル）。
