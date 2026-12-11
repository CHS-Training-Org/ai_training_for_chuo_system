# Integration Test Instructions（csv-export）

## Purpose
FE（画面 → BFF）→ BE → DB の連携と、Spring Security（ステートレス JWT）とストリーミングの相互作用を確認する。

## 自動化済みのもの（`./gradlew test` / `pnpm test` に含まれる）

| 範囲 | テスト | 確認内容 |
|---|---|---|
| BE の API（MockMvc + H2） | `ReportControllerTest` | ADMIN 200・ヘッダ・BOM・本文、MEMBER/APPROVER 403、未認証 401、不正な日付・期間・ステータスで 400（ストリーミング開始前） |
| BE の書き出し（H2） | `ReservationReportServiceTest` | 期間の半開区間、ステータス、並び順、0 件、501 件（複数ページ）の重複・欠落なし、BOM が 1 回、監査ログ（条件・件数・個人情報を含まないこと） |
| BE の実 HTTP（Tomcat + 本物のフィルタチェーン） | `ReportStreamingSecurityTest` | Bearer JWT で 200 の全件、ASYNC ディスパッチで AccessDenied が出ない、MEMBER 403、無効トークン 401 |
| FE の BFF（MSW） | `reports-csv-route.test.ts` | JWT の付与、クエリのホワイトリスト、BOM のバイト列、BE の 403/400 のそのまま返却、502 |

## 手動の統合確認（ブラウザ。実 DB・実 JWT）

### Setup
```bash
docker compose -f .devcontainer/docker-compose.yml up -d
cd backend  && ./gradlew bootRun            # 変更後のビルドで再起動する（既存のプロセスは古いままなら 500 になる）
cd frontend && pnpm dev                     # http://localhost:3000
```
サインイン画面の「開発専用ロール別ログインボタン」を使う（ブラウザのサインインはローカルでは動作しない）。

### Scenario 1: ADMIN が CSV をダウンロードする
- **手順**: ADMIN でログイン → サイドナビの「帳票出力」→ `/admin/reports` → そのまま「CSV ダウンロード」
- **期待**: 画面は遷移せず、`reservations_yyyyMMdd.csv` が保存される。Excel で開いて文字化けしない。ヘッダ行は日本語で、列は 7 つ。ドラフトを除く全予約が開始日時の昇順に並ぶ

### Scenario 2: 期間とステータスで絞り込む
- **手順**: 開始日（から）・（まで）を入力し、ステータスの一部だけをチェックしてダウンロード
- **期待**: 期間内（`to` はその日の終わりまで）で、選んだステータスの予約だけが出る

### Scenario 3: 権限
- **手順**: MEMBER / APPROVER でログインする
- **期待**: サイドナビに「帳票出力」が出ない。`/admin/reports` を直接開くと 403 画面。`/api/reports/reservations/csv` を直接開くと `{"code":"FORBIDDEN",...}`（BFF が BE の 403 をそのまま返す）

### Scenario 4: エラーの見え方
- **手順**: （ブラウザの日付入力では作れないため）URL に `?from=2026-12-31&to=2026-12-01` を付けて直接開く
- **期待**: `{"code":"VALIDATION_ERROR","message":"from は to 以前の日付を指定してください"}` が表示される（設計上、画面では事前検知しない）

### Scenario 5: CSV インジェクション対策
- **手順**: 予約の利用目的に `=1+1` を入れて申請 → ダウンロード → Excel で開く
- **期待**: 数式として実行されず、`'=1+1` と表示される

## Cleanup
```bash
docker compose -f .devcontainer/docker-compose.yml down   # 必要なら
```
