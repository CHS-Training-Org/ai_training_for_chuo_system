# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"] -->|"Runtime: REST API"| BE["backend"]
    BE -->|"Runtime: JDBC"| DB[("PostgreSQL")]
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Actions が REST API を呼ぶ。レスポンスの形は `frontend/src/lib/types/api.ts` の Zod スキーマとバックエンドの DTO が一致している必要がある

## External Dependencies

### frontend（`package.json` より）
- `next` ^15.5.28、`react` ^19.3.1 - アプリ基盤
- `zod` ^3.25.76 - スキーマ検証
- `react-hook-form` ^7.91.0 - フォーム
- `zustand` ^5.0.16 - 状態管理（`src` では未使用）
- `lucide-react` - アイコン
- カレンダー用ライブラリ（`react-big-calendar`、`@fullcalendar/react` 等）は未導入。導入する場合は `pnpm add` の前にライセンスを確認する

### backend（`build.gradle.kts` より）
- Spring Boot 4.0.6 の各 starter（web、data-jpa、validation、actuator、oauth2-resource-server）
- Flyway、PostgreSQL ドライバ、springdoc-openapi 3.0.1、logstash-logback-encoder 8.0
