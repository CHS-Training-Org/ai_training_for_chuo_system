# Unit Test Execution（csv-export）

## Run Unit Tests

### 1. すべてのテストを実行
```bash
cd backend  && ./gradlew test
cd frontend && pnpm test
```
特定のテストだけを実行する場合
```bash
cd backend  && ./gradlew test --tests "*ReservationCsvFormatter*" --tests "*ReservationReportCriteriaTest"
cd frontend && pnpm test reports-csv-route reports-page nav-items
```

### 2. 結果の確認（2026-12-11 の実測）
- **backend**: 27 スイート 202 件、失敗 0、スキップ 0。うち本課題の新規は 49 件
  - `ReservationCsvFormatterTest` 13、`ReservationCsvFormatterPropertyTest` 5（各 1000 試行）、`ReservationReportCriteriaTest` 7、`ReservationReportServiceTest` 10、`ReportControllerTest` 11、`ReportStreamingSecurityTest` 3
- **frontend**: 13 ファイル 103 件、失敗 0。うち本課題の新規は `reports-csv-route` 9、`reports-page` 5、`nav-items`（更新）
- **カバレッジ**: 計測していない（Jacoco などは未導入）。数値の目標もない
- **レポートの場所**: `backend/build/reports/tests/test/index.html`、`backend/build/test-results/test/*.xml`

### 3. プロパティテスト（PBT。AI-DLC の拡張: Partial）
- 対象: `ReservationCsvFormatterPropertyTest`（P-01・P-02・P-03・P-04・P-05）と `ReservationReportCriteriaTest` の P-06
- **失敗時の確認方法（PBT-08）**
  1. シードと縮小後の入力は、そのテストの標準出力（`backend/build/test-results/test/TEST-...PropertyTest.xml` の `system-out`、または `build/reports/tests/test/` の HTML）に出る。`seed = <数値>` と、縮小された最小の入力（Shrunk Sample）
  2. 再現するには、そのシードを固定する: `@Property(seed = "<数値>")` を一時的に付けて実行する（確認後に外す）
  3. jqwik は失敗した入力を `backend/.jqwik-database` に記録し、次の実行でそれを最初に試す（`.gitignore` 済み。コミットしない）
  4. 見つかった失敗は、例示ベースの回帰テスト（`ReservationCsvFormatterTest`）に恒久的に追加する
- **成功時にも、各プロパティのシードがテスト結果 XML に記録される**（5 つ中 5 つで確認）
- **注意（CI での見え方）**: `./gradlew test` はテストの標準出力を、失敗時もコンソールに出さない。CI（`CI Backend`）にはテストレポートを保存する設定もない。そのため、CI で PBT が失敗した場合にシードを知るには、ローカルで再実行するか、CI の設定を変える必要がある。→ `build-and-test-summary.md` の「要判断」を参照

### 4. 失敗したテストの直し方
1. 出力（上記）で失敗したテストとケースを特定する
2. コードを直す（テストの期待を直すのは、仕様が変わったときだけ）
3. 全件を再実行して緑にする
