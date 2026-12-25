# Unit Test Execution - usage-statistics

- **作成日時**: 2026-12-21T08:45:37Z

## 実行

コマンドはすべてリポジトリのルート（`/workspace`）から実行する。BE は `(cd backend && ...)`、FE は `pnpm --dir frontend ...` で呼ぶ（作業ディレクトリは移さない）。

```bash
# バックエンド（JUnit 5 + H2 + Mockito）
(cd backend && ./gradlew test)
(cd backend && ./gradlew test --tests "*StatisticsServiceTest" --tests "*ReservationRepositoryStatisticsTest" --tests "*StatisticsControllerTest")   # 本課題のみ

# フロントエンド（Vitest + MSW + Testing Library）
pnpm --dir frontend test
pnpm --dir frontend test statistics nav-items   # 本課題のみ
```

## 期待する結果
- BE: 179 件成功、失敗 0、スキップ 0（本課題で追加した 28 件を含む）
- FE: 15 ファイル 111 件成功（本課題で追加・更新した 5 ファイルの 31 件を含む。うち `nav-items.test.ts` は全 13 件で、追加は 1 件）
- レポートの場所（ルートからの相対パス）: BE は `backend/build/reports/tests/test/index.html`（XML は `backend/build/test-results/test/`）、FE は標準出力

## 本課題で追加したテスト

| 対象 | ファイル | 件数 | 確かめること |
|---|---|---|---|
| BE | `application/StatisticsServiceTest` | 10 | 切り詰め（収まる、開始前、終了後、両側 44,640 分、隣接で 0）、件数と合計（3 件・300 分）、0 件・無効なリソース、並び順、`from >= to` |
| BE | `domain/ReservationRepositoryStatisticsTest` | 5 | JPQL の重なり、隣接の除外、PENDING・REJECTED・CANCELLED・DRAFT の除外、JOIN FETCH（H2） |
| BE | `presentation/StatisticsControllerTest` | 13 | ADMIN で 200、秒なしの日時で 200、並び順、MEMBER・APPROVER で 403、欠落 3 種・不正な日時 2 種・`from == to`・`from > to` で 400、OpenAPI への反映 |
| FE | `lib/statistics.test.ts` | 5 | 当月の Asia/Tokyo 境界（UTC 11/30 16:00Z → 12 月、12/31 14:59Z と 15:00Z、年の繰り上がり）、時間の換算 |
| FE | `server/actions/statistics.test.ts` | 3 | クエリ、Zod の検証、400 |
| FE | `app/admin/statistics/StatisticsPeriodForm.test.tsx` | 5 | 初期値、遷移先の URL、`from > to`・`from == to`・空欄で遷移しない |
| FE | `app/admin/statistics/UsageTable.test.tsx` | 5 | 件数・時間・状態、無効なリソース、予約なしのメッセージの有無、グラフ 2 つの見出し |
| FE | `layout/nav-items.test.ts`（更新） | 1 件を追加、1 件を更新 | ADMIN にだけ「利用実績」が出る |

## 失敗したとき
1. BE は `backend/build/reports/tests/test/index.html`、FE は標準出力で失敗したテストを特定する
2. 集計の期待値が合わないときは、境界（半開区間、隣接は重ならない）から確かめる
3. 直して、全体をもう一度実行する

## 既知の出力
- FE の `UsageTable.test.tsx` の実行時に、recharts の「The width(0) and height(0) of chart should be greater than 0」が stderr に出る。jsdom ではコンテナの幅が 0 になるため。テストは失敗しない
