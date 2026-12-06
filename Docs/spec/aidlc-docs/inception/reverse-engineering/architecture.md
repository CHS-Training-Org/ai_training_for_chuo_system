# System Architecture

## System Overview

Next.js 15（App Router）が UI と BFF（Server Actions）を担い、Spring Boot 4 の REST API を呼ぶ 2 層構成。バックエンドは domain / application / presentation / infrastructure の 4 レイヤー。

## Architecture Diagram

```text
Browser
  |
  v
Next.js (app/ ページ = Server Component)
  |  searchParams
  v
server/actions/*.ts  (BFF, zod 検証, api-client)
  |  HTTP + JWT
  v
presentation (Controller / dto)
  |
  v
application (Service)
  |
  v
domain (Entity / Repository IF) --> Spring Data JPA --> PostgreSQL
```

## Component Descriptions

### frontend/src/app/(authenticated)/resources
- **Purpose**: リソース一覧画面。`page.tsx` が searchParams を受けて `listResourcesAction` を呼び、`ResourceFilterForm.tsx`（Client Component）が URL パラメータを更新する。
- **Dependencies**: server/actions/resources.ts、components/ui/*
- **Type**: Application

### backend ResourceController / ResourceService / ResourceRepository
- **Purpose**: `GET /api/resources` ほかリソース API。
- **Responsibilities**: ロール別一覧（ADMIN は inactive 含む）、カテゴリ絞り込み、from/to の空きフィルタ（Java 側で重複判定、手動ページネーション）。
- **Type**: Application

## Data Flow

一覧表示: ブラウザ → `/resources?category&from&to&page` → `listResourcesAction` → `GET /api/resources` → `ResourceService.list` → `ResourceRepository`。
from/to 指定時は候補を全件取得 → 占有予約を 1 クエリで取得 → Java で除外 → 手動ページネーション。未指定時は Repository のページネーションを使う。

## Integration Points

- **External APIs**: なし
- **Databases**: PostgreSQL（本番）、H2（テスト）
- **Third-party Services**: Cognito（認証）

## Infrastructure Components

- Docker Compose（`.devcontainer/docker-compose.yml`）。CDK / Terraform なし。
