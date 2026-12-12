# System Architecture

## System Overview
Next.js（BFF + UI）が Server Actions 経由で Spring Boot の REST API（`/api/*`）を呼ぶ。バックエンドは 4 レイヤー（presentation / application / domain / infrastructure）、DB は PostgreSQL（Flyway で管理）。

## Architecture Diagram
```
+----------+     +------------------+     +----------------+     +------------+
| Browser  | --> | Next.js (BFF/UI) | --> | Spring Boot    | --> | PostgreSQL |
+----------+     | Server Actions   |     | /api/* (JWT)   |     +------------+
                 +------------------+     +----------------+
```

## Component Descriptions
### backend
- **Purpose**: REST API。JWT を OAuth2 Resource Server で検証し、`custom:role` を `ROLE_*` に変換する
- **Dependencies**: PostgreSQL、cognito-local（JWK）
- **Type**: Application
### frontend
- **Purpose**: 画面と BFF。`createApiClient(getAccessToken)` が JWT を付与して backend を呼ぶ
- **Type**: Application

## Data Flow
予約一覧: 画面 -> `listReservationsAction` -> `GET /api/reservations` -> `ReservationService.list`（ADMIN は全件、それ以外は本人分）-> `ReservationRepository.find*Fetch`

## Integration Points
- **External APIs**: なし
- **Databases**: PostgreSQL（`reservations` ほか）
- **Third-party Services**: Cognito（ローカルは cognito-local）

## Infrastructure Components
- **Deployment Model**: DevContainer + Docker Compose
