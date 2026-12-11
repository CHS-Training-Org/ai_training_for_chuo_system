# System Architecture

## System Overview
Next.js（BFF + UI）が Spring Boot の REST API を Server Actions 経由で呼ぶ 2 層構成。BE は domain / application / presentation / infrastructure の 4 層。

## Architecture Diagram

```mermaid
flowchart LR
    Page["resources/page.tsx (Server Component)"] --> Action["listResourcesAction (Server Action)"]
    Form["ResourceFilterForm (Client)"] -->|"router.push 検索条件をURLへ"| Page
    Action -->|"GET /api/resources"| Ctrl["ResourceController"]
    Ctrl --> Svc["ResourceService"]
    Svc --> Repo["ResourceRepository (Spring Data JPA)"]
    Svc --> RRepo["ReservationRepository"]
    Repo --> DB[("PostgreSQL resources")]
```

## Component Descriptions
### ResourceController
- **Purpose**: `GET /api/resources` の受付。`from`/`to` の同時指定検証、ロール判定（ADMIN か）。
- **Dependencies**: ResourceService
- **Type**: Application

### ResourceService
- **Purpose**: 一覧の業務ロジック。`from`/`to` 無し → `listPaginated`（リポジトリのページング）。有り → `listWithAvailabilityFilter`（全候補取得 → Java で重複判定 → 手動ページング）。
- **Dependencies**: ResourceRepository, ReservationRepository

### ResourceRepository
- **Purpose**: 派生クエリ 6 本（`findByIsActiveTrue` / `findByCategoryAndIsActiveTrue` / `findByCategory` の Page 版と List 版）。ADMIN 用と非 ADMIN 用で系統が分かれている。

## Data Flow
カテゴリ有無 × ADMIN 有無 × ページング有無の組み合わせごとに別メソッドが呼ばれる。キーワード追加でこの組み合わせがさらに増える点が設計上の論点（Application Design / Functional Design で扱う）。

## Integration Points
- **Databases**: PostgreSQL（本番）、H2（テスト）。
