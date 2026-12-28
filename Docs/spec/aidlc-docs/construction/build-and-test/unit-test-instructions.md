# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests
```bash
cd backend && ./gradlew test
cd frontend && pnpm test
```
単一のクラスやファイルだけを実行するとき：
```bash
cd backend && ./gradlew test --tests "*ResourceServiceTest"
cd frontend && pnpm test resources pagination-nav
```

### 2. Review Test Results
- **Expected**: BE は 149 件が成功（失敗 0、エラー 0、スキップ 0）、FE は 91 件が成功
- **Test Coverage**: 計測していない（カバレッジの閾値は定めていない）
- **Test Report Location**: BE は `backend/build/test-results/test/`（XML）と `backend/build/reports/tests/test/`、FE はコンソール出力

### 3. 今回追加・変更したテスト
- `ResourceServiceTest`：既存 4 か所の `list(...)` 呼び出しを 6 引数に変更。新規 12 件（`ListWithKeyword` 6 件、`KeywordPattern` 6 件）
- `resources.test.ts`（2 件）、`pagination-nav.test.ts`（2 件）、`ResourceFilterForm.test.tsx`（新規 7 件）

### 4. Fix Failing Tests
失敗したら、出力の該当テストを確認し、原因を直してから再実行する。テストの期待値を、実装に合わせて黙って変えない。
