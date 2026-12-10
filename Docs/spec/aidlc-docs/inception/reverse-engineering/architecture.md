# System Architecture

## System Overview
Next.js（BFF + UI）が Server Actions 経由で Spring Boot の REST API を呼ぶ 2 層構成。バックエンドは domain / application / presentation / infrastructure の 4 レイヤー。

## Architecture Diagram

```mermaid
flowchart LR
    Page["page.tsx (Server Component)"] --> Action["listResourcesAction"]
    Form["ResourceFilterForm (Client)"] -->|"router.push ?category,from,to"| Page
    Action -->|"GET /api/resources"| Ctrl["ResourceController"]
    Ctrl --> Svc["ResourceService.list"]
    Svc --> Repo["ResourceRepository"]
    Svc --> RRepo["ReservationRepository"]
    Repo --> DB[("PostgreSQL")]
```

## Component Descriptions
### ResourceService.list
- **Purpose**: 一覧取得。from/to 両方指定時は全候補を取得し Java 側で占有重複を除外して手動ページネーション。それ以外は Repository のページネーションを使用
- **Dependencies**: ResourceRepository, ReservationRepository
- **Type**: Application

## Data Flow
フォーム送信 → URL searchParams 更新 → page.tsx が listResourcesAction 呼び出し → BE が Page を返却 → カード描画。

## Integration Points
- **External APIs**: なし
- **Databases**: PostgreSQL（`resources`, `reservations`）
- **Third-party Services**: なし

## Infrastructure Components
本作業の対象外（変更なし）。
