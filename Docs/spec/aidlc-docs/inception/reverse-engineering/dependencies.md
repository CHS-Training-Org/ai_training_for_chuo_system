# Dependencies

## Internal Dependencies

```
page.tsx -> listResourcesAction -> GET /api/resources
ResourceController -> ResourceService -> ResourceRepository, ReservationRepository
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Action が REST API を呼ぶ。レスポンスは Zod スキーマ（`ResourceResponseSchema`）で検証される

## External Dependencies

- 本課題で新規の外部依存は不要の見込み（JPQL の `lower()` / `like`、または Spring Data JPA の `Specification` は既存依存に含まれる）
