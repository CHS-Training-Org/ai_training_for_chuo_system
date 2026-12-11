# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"] -->|"REST /api"| BE["backend"]
    BE --> PG[("PostgreSQL")]
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Actions が `GET /api/resources` を呼ぶ

## External Dependencies
- 本課題で追加が必要な外部依存は無い見込み（Spring Data JPA の既存機能で足りる）。
