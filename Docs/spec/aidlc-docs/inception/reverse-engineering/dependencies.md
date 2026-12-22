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
- **Reason**: Server Action が `BACKEND_URL` の REST API を呼ぶ。型はコード共有ではなく、frontend の zod スキーマで別に持つ。応答の形を変える（たとえば単一から複数件）と、`ReservationResponseSchema` の検証が失敗する。

### backend depends on PostgreSQL
- **Type**: Runtime
- **Reason**: 永続化。本番は `ddl-auto: validate` と Flyway で、エンティティとマイグレーションの名前・型・NULL 可否が一致している必要がある。テストは H2 で代替し、Flyway は無効（マイグレーションの SQL はテストで実行されない）。

### 予約まわりの内部依存
- `ReservationService` は `ResourceRepository`（悲観ロック）、`ReservationRepository`、`ApprovalService` に依存する。
- `ResourceService.overlaps`（`public static`）を、`ReservationService` と `ApprovalService` が、時間帯の重複判定に使う。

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
