# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests
```bash
# backend（JUnit 5、Mockito、H2。Controller の結合テストも同じコマンドで実行される）
cd backend && ./gradlew test

# 特定のクラスだけ実行する場合
./gradlew test --tests "*ResourceServiceTest"
./gradlew test --tests "*ResourceControllerTest"
./gradlew test --tests "*ResourceSpecificationsTest"

# frontend（Vitest、MSW）
cd frontend && pnpm test
pnpm test resources     # resources.test.ts だけ
```

### 2. Review Test Results
- **Expected**: backend は 152 件が pass（失敗 0、スキップ 0）。frontend は 82 件が pass
- **Test Coverage**: 未計測（カバレッジの測定は設定していない）
- **Test Report Location**: backend は `backend/build/test-results/test/*.xml` と `backend/build/reports/tests/test/index.html`

### 3. 今回追加したテスト
- `ResourceSpecificationsTest`（7 件）：LIKE のエスケープ（`%`、`_`、`\`、組み合わせ）
- `ResourceServiceTest` の `List_Keyword`（10 件）：`keyword` が null、空、空白のみ（半角と全角）のとき従来の経路を使い、あるときだけ Specification を使うこと。期間指定との組み合わせ
- `ResourceControllerTest`（12 件追加）：H2 の実データで、名称または説明への一致、大文字と小文字の無視、空白の除去、`%` と `_` の文字としての扱い、カテゴリや期間との AND、ロールによる無効リソースの見え方
- `resources.test.ts`（2 件追加）：`keyword` を API に中継すること、未指定と空文字では付けないこと

### 4. Fix Failing Tests
失敗したときは、`backend/build/test-results/test/` の該当 XML と、`./gradlew test` の出力を確認する。

> **注意**：`ResourceControllerTest` の既存テスト `create_adminWithValidRequest_returns201...` は、API で作成した「新会議室」を削除しない（後片付けはシードの分だけ）。このため、一般的な語（「会議室」など）と `totalElements` を組み合わせて検証すると、実行順序によって結果が変わる。今回、キーワード検索のテストで件数を検証するものは、専用の語（「第1会議室」）を使っている。
