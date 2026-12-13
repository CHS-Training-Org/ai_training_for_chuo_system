# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"] -->|HTTP JSON| BE["backend"]
    Pres["presentation"] --> App["application"]
    App --> Dom["domain"]
    Infra["infrastructure"] --> Pres
```

テキスト表現：frontend → backend（HTTP）。backend 内は presentation → application → domain。

### frontend depends on backend

- **Type**: Runtime
- **Reason**: Server Actions が `/api/*` を呼ぶ

## External Dependencies

### spring-boot-starter-data-jpa

- **Purpose**: 永続化。キーワード検索の実装方式（派生クエリ / `@Query` / Specification）に直結
- **License**: Apache-2.0

### springdoc-openapi-starter-webmvc-ui 3.0.1

- **Purpose**: OpenAPI ドキュメント（`@RequestParam` を追加すると自動で反映される）
- **License**: Apache-2.0

### next / react / zod / msw / vitest

- **Purpose**: フロントエンドの実行とテスト
- **License**: MIT
