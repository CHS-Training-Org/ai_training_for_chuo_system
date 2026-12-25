# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
  frontend -->|REST API| backend
  backend -->|JPA| PostgreSQL
  frontend -->|OIDC| Cognito
  backend -->|JWT 検証| Cognito
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Actions が `/api/...` を呼ぶ。API の入力が変わっても、追加の任意パラメータなら既存の呼び出し元（`admin/resources/page.tsx`、`reservations/new/page.tsx`）は影響を受けない。

## Application 内の依存方向（バックエンド）

`presentation` から `application`、`application` から `domain`。`ResourceService` は `presentation.dto` の DTO を import している（既存の実装）。

## External Dependencies

バージョンは `technology-stack.md` を参照する。ライセンスは今回の解析では確認していない。
