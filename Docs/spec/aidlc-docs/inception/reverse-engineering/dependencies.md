# Dependencies

## Internal Dependencies
```mermaid
flowchart LR
    FE["frontend"] -->|HTTP JSON| BE["backend"]
    BE --> DB[("PostgreSQL")]
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Action から `BACKEND_URL` 経由で REST を呼ぶ

## External Dependencies
- CSV 生成ライブラリは未導入（`opencsv` 等を追加するか手書きかは Requirements Analysis で判断）
- springdoc-openapi 3.0.1、better-auth、zod、react-hook-form（バージョンは build.gradle.kts / package.json 参照）
