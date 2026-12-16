# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"]
    BE["backend"]
    DB[("PostgreSQL")]
    SPEC["docs-next spec"]
    FE -->|"REST API"| BE
    BE --> DB
    SPEC -.->|"Spec-first の参照元"| FE
    SPEC -.->|"Spec-first の参照元"| BE
```

### frontend depends on backend
- **Type**: Runtime（HTTP）
- **Reason**: Server Action が `BACKEND_URL` の REST API を呼ぶ。型はコード共有ではなく、frontend の zod スキーマで別に持つ。

### backend depends on PostgreSQL
- **Type**: Runtime
- **Reason**: 永続化。テストは H2 で代替する（Flyway は無効、`ddl-auto: create-drop`）。

## External Dependencies

### Spring Boot 4.0.6
- **Purpose**: backend の基盤
- **License**: Apache-2.0

### Next.js ^15.5
- **Purpose**: frontend の基盤
- **License**: MIT

### Better Auth ^1.7
- **Purpose**: 認証クライアント。ローカルでは Cognito プロバイダの OAuth が成立しないため、開発用ロール別ログインを併用する。
- **License**: MIT

### Springdoc 3.0.1、Flyway、Lombok 1.18.38
- **Purpose**: API ドキュメント、マイグレーション、ボイラープレート削減
- **License**: Apache-2.0（Lombok は MIT）
