# Dependencies

## Internal Dependencies

```
frontend --(HTTP, Server Actions)--> backend --(JDBC)--> PostgreSQL
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: `listResourcesAction` などの Server Action が `/api/*` を呼ぶ。契約は `docs-next/docs/spec/api-spec.md` と、フロントエンドの zod スキーマ（`src/lib/types/api.ts`）

### backend 内のレイヤー依存
- `presentation` → `application` → `domain`。`infrastructure` は設定とセキュリティ
- `application`（`ResourceService`）が `presentation.dto`（`ResourceResponse` など）を import している。4 レイヤーの純粋な一方向にはなっていない

## External Dependencies

バージョンは `Technology Stack` を参照する。ライセンスは本調査では確認していない。

- **Spring Data JPA**：`ResourceRepository`。検索ロジックの追加先に影響する
- **zod**：API レスポンス検証。`keyword` はリクエスト側のためスキーマ変更は不要の見込み（`ResourceResponse` のフィールドは増えない）
- **MSW**：Server Action のユニットテストで API をモックする
