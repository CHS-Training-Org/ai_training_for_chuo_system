# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests
```bash
cd backend && ./gradlew test
cd frontend && pnpm test
# このユニットのテストだけ
cd backend && ./gradlew test --tests "*CsvWriterTest" --tests "*ReportServiceTest" --tests "*ReservationStatusLabelTest"
cd frontend && pnpm test csv-report api-client-raw reservations-csv-route ReservationCsvForm nav-items
```

### 2. Review Test Results
- **Expected**: backend 182 件、frontend 115 件。失敗 0
- **Unit tests（このユニット）**: `CsvWriterTest`（17）、`ReportServiceTest`（9）、`ReservationStatusLabelTest`（1）、`csv-report.test.ts`（9）、`api-client-raw.test.ts`（3）、`reservations-csv-route.test.ts`（6）、`ReservationCsvForm.test.tsx`（6）、`nav-items.test.ts`（更新）
- **Test Report Location**: `backend/build/reports/tests/test/index.html`、`backend/build/test-results/test/`

### 3. Fix Failing Tests
1. 出力（上記のレポート、または `pnpm test` の差分）で失敗したケースを特定する
2. 期待値が仕様（`api-spec.md` §帳票出力、機能設計の business-rules）と合っているかを先に確かめる
3. コードを直して再実行する
