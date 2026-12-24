# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests

```bash
cd backend && ./gradlew test --offline
cd frontend && pnpm test
```

対象だけを実行する場合:

```bash
cd backend && ./gradlew test --tests "*ResourceServiceTest" --tests "*ResourceControllerTest"
cd frontend && pnpm test resources
```

### 2. Review Test Results

- **Expected**: BE 158 件、FE 82 件がすべて pass（失敗 0、エラー 0、スキップ 0）
- **Test Coverage**: 計測は設定していない
- **Test Report Location**: BE は `backend/build/reports/tests/test/index.html`、FE は標準出力

### 3. 今回追加したテスト

| 層 | クラス | 件数 | 確認すること |
|----|--------|------|--------------|
| BE | `ResourceServiceTest.NormalizeKeyword` | 9 | 前後空白と全角スペースの除去、空白のみは未指定 |
| BE | `ResourceServiceTest.ListWithKeyword` | 7 | keyword の有無による経路の分岐、占有除外 |
| BE | `ResourceControllerTest.KeywordSearch` | 19 | H2 の実 DB で、名称一致・説明一致・NULL・大文字小文字・`%` `_` のリテラル扱い、カテゴリとの AND |
| FE | `resources.test.ts` | 2 | keyword がクエリに載る、未指定と空文字では載らない |

### 4. Fix Failing Tests

1. BE は `backend/build/test-results/test/*.xml`、FE は標準出力で失敗したケースを特定する
2. 直して再実行する
