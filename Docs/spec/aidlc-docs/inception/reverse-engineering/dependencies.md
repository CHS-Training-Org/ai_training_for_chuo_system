# Dependencies

## Internal Dependencies

```text
frontend --HTTP(JWT)--> backend --JPA--> PostgreSQL
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: BFF の Server Actions が `/api/...` を呼ぶ。レスポンス形は `lib/types/api.ts` の Zod スキーマと手動で整合させる

## External Dependencies
バージョンは `backend/build.gradle.kts` と `frontend/package.json` を参照。ライセンスは未調査。
