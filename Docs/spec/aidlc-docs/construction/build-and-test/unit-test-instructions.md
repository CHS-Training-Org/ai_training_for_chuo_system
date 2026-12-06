# Unit Test Execution

## Run Unit Tests

```bash
cd backend && ./gradlew test
cd frontend && pnpm lint && pnpm format:check && pnpm test
```

特定のクラスだけ流すとき:

```bash
cd backend && ./gradlew test --tests "*ResourceServiceTest" --tests "*ResourceControllerTest" --tests "*ResourceSpecificationsTest"
cd frontend && pnpm test resources
```

## Review Test Results
- **Expected**: Backend 139 件 pass、Frontend 82 件 pass、いずれも 0 failures
- **Test Report Location**: `backend/build/test-results/test/`、`backend/build/reports/tests/test/index.html`

## 追加したテスト
- `ResourceServiceTest`: keyword 未指定・空白のみは既存経路、keyword 指定は Specification 経路、from/to 併用
- `ResourceControllerTest`（H2 の実クエリ）: 大文字小文字、名称・説明への一致、trim、空白のみ、`%` と `_` のリテラル扱い、カテゴリと AND、非 ADMIN の inactive 除外と ADMIN の表示、from/to 併用
- `ResourceSpecificationsTest`: `escapeLike`
- `resources.test.ts`: keyword の付与と非付与
