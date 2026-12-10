# Dependencies

## Internal Dependencies
```mermaid
flowchart LR
    FE["frontend"] -->|"REST /api"| BE["backend"]
```
### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Actions が `/api/resources` を呼ぶ

## External Dependencies
本課題で新規追加の予定なし。
