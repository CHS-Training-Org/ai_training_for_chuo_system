# Code Generation Summary（csv-export）

計画: `construction/plans/csv-export-code-generation-plan.md`（Step 1〜20 すべて完了）

## 作成・変更したファイル

### backend（`backend/`）
**変更**
- `build.gradle.kts` — `testImplementation("net.jqwik:jqwik:1.10.2")` を追加（PBT-09）
- `.gitignore` — `.jqwik-database` を追加
- `src/main/java/.../domain/ReservationRepository.java` — `findForReport`（`Slice`、JOIN FETCH、`ORDER BY startAt, id`）を追加

**作成（本体）** — `src/main/java/com/example/bookflow/`
- `application/ReservationCsvRow.java`、`application/ReservationCsvFormatter.java`、`application/ReservationReportCriteria.java`、`application/ReservationReportService.java`
- `presentation/ReportController.java`

**作成（テスト）** — `src/test/java/com/example/bookflow/` ほか
- `application/ReservationCsvFormatterTest.java`（13）、`ReservationCsvFormatterPropertyTest.java`（5 プロパティ × 1000 試行）、`ReservationReportCriteriaTest.java`（7、うち 1 つは P-06 のプロパティ）、`ReservationReportServiceTest.java`（10。501 件の複数ページを含む）
- `presentation/ReportControllerTest.java`（11）、`ReportStreamingSecurityTest.java`（3。**計画外の追加**。下記）
- `support/RfcCsvParser.java`、`support/ReservationCsvRowArbitraries.java`
- `src/test/resources/jqwik.properties`

### frontend（`frontend/`）
**変更**: `src/components/layout/nav-items.ts`（「帳票出力」を ADMIN に追加）、`tests/unit/layout/nav-items.test.ts`

**作成**
- `src/app/api/reports/reservations/csv/route.ts`（BFF Route Handler）
- `src/app/(authenticated)/admin/reports/page.tsx`
- `tests/unit/server/reports-csv-route.test.ts`（9）、`tests/unit/admin/reports-page.test.tsx`（5）

### 仕様（update-spec で実装前に更新済み）
`docs-next/docs/spec/{api-spec,screen-spec,requirements,index}.md`、`docs-next/static/diagrams/spec/screen-spec-navigation.drawio`

## 実行結果（この環境で実測）

| 確認 | 結果 |
|---|---|
| `./gradlew spotlessCheck checkstyleMain test` | 成功。27 スイート 202 件、失敗 0・スキップ 0 |
| `pnpm test` | 成功。13 ファイル 103 件 |
| `pnpm lint` / `pnpm format:check` / `tsc --noEmit` | いずれも終了コード 0 |
| 実 PostgreSQL（開発 DB、別ポート 8081 に今回のビルドを起動して `curl`） | ADMIN: 200、BOM（`ef bb bf`）、`text/csv;charset=UTF-8`、`Content-Disposition`、`Cache-Control: no-store`、期間・ステータスの絞り込み、0 件はヘッダのみ。MEMBER: 403。`from > to` と不正な `status`: 400。検証後に 8081 は停止済み |

## 設計リスクの結果

- **jqwik と JUnit 6**: jqwik 1.10.2 は JUnit 6.0.3 上で動作した（1000 試行を結果ファイルで確認）。
- **ASYNC ディスパッチと Spring Security**: 問題なし。`MockMvc` + `@WithMock*` は認証情報をテスト用ホルダーに置くため、この問題を再現できないと判断し、計画外で `ReportStreamingSecurityTest`（実 Tomcat、Bearer JWT）を追加した。書き出しは別スレッドで完了し、AccessDenied は出なかった。`SecurityConfig` の変更は不要だった。

## PBT Compliance（Partial: PBT-02・03・07・08・09）

| ルール | 判定 | 根拠 |
|---|---|---|
| PBT-02 Round-trip | 準拠 | P-01（エスケープ→読み戻し）、P-05（CSV 全体の読み戻し）。生成した入力を使用 |
| PBT-03 Invariant | 準拠 | P-02（sanitize）、P-04（行数・列数）、P-06（期間の境界）。P-03（冪等性）は助言として実施 |
| PBT-07 Generator Quality | 準拠 | `ReservationCsvRowArbitraries` に集約。`,` `"` `\r` `\n`、先頭 `= + - @`、Unicode・サロゲートペア・空文字を含む。日時は 2020〜2035 年に制約 |
| PBT-08 Shrinking / Reproducibility | 準拠 | 縮小は無効にしていない。意図的に `sanitize` から `+` を外して実測し、失敗時に `seed = 7499872730817542130` が出力され、最小例 `"+"` まで縮小されることを確認（ソースは元に戻し済み）。通常の `./gradlew test` に含まれ、CI で実行される |
| PBT-09 Framework Selection | 準拠 | jqwik 1.10.2（生成器・縮小・シード再現・JUnit 統合） |
| （助言）PBT-01 / 04〜06 / 10 | — | 強制対象外。PBT-01 の性質の洗い出しは Functional Design で実施済み |

注: P-04 のうち「BOM が 1 回だけ」は、BOM を書く `ReservationReportService` の例示テスト（`writeCsv_bomAppearsExactlyOnce`）で確認している。Formatter 単体のプロパティには含まれない。

## 確認できていないこと

1. **ブラウザでの画面操作**（`/admin/reports` の表示、フォーム送信、ダウンロード、サイドナビ）。フロントエンドの開発サーバーが起動しておらず、実画面では確認していない。コンポーネントの描画（Vitest）と BFF（MSW）、BE（実 PostgreSQL）を別々に確認した。FE→BFF→BE を通した一連の経路は未確認。
2. **本番プロファイル（JSON 構造化ログ）でのダウンロード記録**。開発プロファイルではメッセージ「予約 CSV を出力した」の出力のみ確認した。`userId`・`from`・`to`・`statuses`・`rowCount`・`elapsedMillis` の各項目が JSON に出ることは、コード上の `kv(...)` でのみ確認している。
3. **10 万件規模の性能**（NFR-P3。任意の手動確認。Build and Test の手順書に記載予定）。
4. **8080 で動いている既存のバックエンド**は変更前のビルドのため、`/api/reports/reservations/csv` は 500 を返す。実画面で試すには再起動が必要。
5. `checkstyleTest` には、新規・既存のテストの命名（`method_condition_expected`、ADR-018）に対する警告が出る。CI の対象は `checkstyleMain` で、その警告 2 件（`findByResource_IdAndStatusIn` など）は既存コード由来。

## 計画からの差分

- 追加: `ReportStreamingSecurityTest`（実 Tomcat）。
- 実施した任意項目: `/admin/reports` の描画テスト（`@testing-library/react` が使えたため）。

## 追記（PR レビュー観点2 の指摘対応）

- 変異テストで、ダウンロードの監査ログ（NFR-S6）の呼び出しを削除しても全テストが通ることを確認した
- `ReservationReportServiceTest` に 2 件を追加した: 条件（from・to・statuses）・userId・rowCount・elapsedMillis が構造化フィールドに出ること、申請者名・リソース名・目的・メールがログに出ないこと、期間省略時は from・to が null であること
- 追加後、監査ログの除去・rowCount の固定・userId の除去・個人情報の混入・to の記録のずれ、の 5 変異をすべて検出
- backend は 27 スイート 202 件、失敗 0
