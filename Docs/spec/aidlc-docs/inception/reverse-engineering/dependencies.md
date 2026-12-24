# Dependencies

## Internal Dependencies
```
ResourceController -> ResourceService -> ResourceRepository
                                      -> ReservationRepository
page.tsx -> listResourcesAction -> GET /api/resources
page.tsx -> ResourceFilterForm, PaginationNav
```

### frontend depends on backend
- **Type**: Runtime（HTTP）
- **Reason**: Server Action が REST API を呼ぶ。`keyword` は BE と FE の両方を同じ変更で足す縦切りになる

## External Dependencies
バージョンは `technology-stack.md` を参照。今回の課題で新しい外部依存は足さない想定。
