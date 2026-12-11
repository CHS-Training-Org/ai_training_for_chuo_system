# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"] -->|"REST (JWT)"| BE["backend"]
    BE --> DB[("PostgreSQL")]
```

### frontend depends on backend

- **Type**: Runtime
- **Reason**: Server Action が `GET /api/resources` を呼ぶ。`keyword` の追加は BE を先に用意する

### ResourceController depends on ResourceService depends on Repository

- **Type**: Compile
- **Reason**: 4 レイヤー（presentation → application → domain）。逆方向の依存は作らない

## External Dependencies

- 本課題で新規の外部依存は不要の見込み（JPA の標準機能で足りる）。ライセンス確認の対象なし
