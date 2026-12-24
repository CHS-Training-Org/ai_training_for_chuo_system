# Unit Test Execution

```bash
cd backend && ./gradlew test spotlessCheck checkstyleMain
cd ../frontend && pnpm lint && pnpm format:check && pnpm test
```

- backend のレポート：`backend/build/reports/tests/test/index.html`
- backend の `ResourceControllerTest` は H2 を使う結合テストで、`./gradlew test` に含まれる
