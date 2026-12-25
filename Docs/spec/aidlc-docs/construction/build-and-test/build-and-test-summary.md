# Build and Test Summary - usage-statistics

- **作成日時**: 2026-12-21T08:50:55Z

## Build Status
- **BE**: `./gradlew clean build` 成功（jar 生成）
- **FE**: `pnpm lint` / `pnpm format:check` / `npx tsc --noEmit` / `pnpm build` 成功
- **ドキュメントサイト**: `bash scripts/build-docs.sh` 成功（Code Generation の Step 1 で実行。以後、仕様書は変更していない）
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`、`frontend/.next/`（`/admin/statistics` の First Load JS は 243 kB）

## Test Execution Summary
| 種別 | 結果 |
|---|---|
| BE ユニット・結合（JUnit + H2） | 179 件 pass、failures 0、errors 0、skipped 0（本課題で 28 件を追加） |
| FE ユニット（Vitest + MSW） | 15 ファイル 111 件 pass |
| 画面の手動確認（PostgreSQL、recharts の見た目、ADMIN 以外の 403 画面） | **実施済み・すべて OK**（シナリオ 1〜11。学習者が実施し、チャットで報告。確認用データは削除、無効にしたリソースは元に戻した。詳細は下の「画面の手動確認の結果」） |
| Playwright E2E | 未実施（本課題で追加していない） |
| Performance / Security | 対象外（要件に性能・セキュリティ要件なし。拡張機能は無効） |

## 画面の手動確認の結果
- **確認者**: 学習者（2026-12-21 に報告。実施の詳細な時刻・画面の記録はこのリポジトリには残していない）
- **手順**: `integration-test-instructions.md` のシナリオ 1〜11
- **結果**: 11 件すべて OK

| # | 確認した内容 | 結果 |
|---|---|---|
| 1 | ADMIN のサイドナビに「利用実績」が出る | OK |
| 2 | 当月が初期値で、棒グラフ 2 つと一覧表が出る | OK |
| 3 | 期間を変えると再取得・再描画され、件数・時間・並び順が期待どおり（PostgreSQL で動作） | OK |
| 4 | 開始が終了以降だとメッセージが出て、URL が変わらない | OK |
| 5 | 予約のない期間で「承認済みの予約はありません」が出る | OK |
| 6 | 不正な期間の URL でも画面が落ちず、メッセージが出る | OK |
| 7 | 無効にしたリソースも一覧表に出て、状態が「無効」 | OK |
| 8 | ツールチップに値と単位が出て、棒の色が青（黒ではない） | OK |
| 9 | MEMBER はナビに出ず、直接開くと 403 画面 | OK |
| 10 | APPROVER も同じ | OK |
| 11 | OpenAPI に `/api/statistics/resources` が載っている | OK |

- **後片付け**: 確認用の予約データ（`91000000-...`）を削除し、無効にしたリソースは元に戻した（学習者の報告）
- 「自動テストでは確かめていないこと」の 4 項目（PostgreSQL での JPQL、棒グラフの描画、画面側の 403、不正な期間の URL）は、このシナリオで確認できた

## 自動テストでは確かめていないこと（自動テストの範囲）
- **PostgreSQL での JPQL**: 自動テストは H2 のみ。重なり条件は `start_at < :to AND end_at > :from` で、方言に依存する構文は使っていないが、実 DB では未確認（シナリオ 3）
- **棒グラフの描画**: jsdom では recharts の幅が 0 になるため、グラフ枠と見出しだけを確かめている。棒の色（`var(--primary)`）と形はシナリオ 2・3・8 で確かめる
- **ADMIN 以外が `/admin/statistics` を直接開いたときの 403 画面**: `AdminLayout`（既存）が止める構成で、API 側の 403 は自動テストで確認済み。画面側はシナリオ 9・10
- **`from` や `to` が不正な URL を開いたとき**: `page.tsx` が 400 を受けてメッセージを出す分岐は自動テストがない（シナリオ 6）

## 注意点
- Checkstyle の警告は、main が 2 件（既存の派生クエリ名）、test が 182 件（既存の `メソッド名_条件_結果` 形式の `MethodName`。本課題のテストも同形式）。ビルドは失敗しない
- テスト実行時に recharts の「width(0) and height(0)」が stderr に出るが、失敗ではない
- 期間の上限は設けていない（要件の既知のリスク。全件を Java で集計するため、予約が非常に多い DB では遅くなりうる）

## Overall Status
- **自動テスト**: 成功
- **画面の手動確認**: 成功（シナリオ 1〜11）
- **Ready for Operations**: Yes。コミット・PR（CI が Operations 相当）に進める
