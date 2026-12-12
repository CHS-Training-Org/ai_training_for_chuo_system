# Integration Test Instructions

## Purpose
backend の Controller から DB まで（H2）と、frontend の Route Handler から backend まで（実環境）の連携を確認する。

## Test Scenarios

### Scenario 1: Controller -> Service -> Repository（H2、自動）
- **Description**: `ReportControllerTest`（16 件）。ADMIN の 200・BOM・ヘッダ、エスケープ、並び順、期間（境界日を含む）、ステータス、0 件、400（`from > to`、日付形式、不正な `status`）、403（MEMBER / APPROVER）、401
- **Run**: `cd backend && ./gradlew test --tests "*ReportControllerTest"`
- **Expected Results**: 16 件成功

### Scenario 2: Route Handler -> backend（MSW、自動）
- **Description**: `reservations-csv-route.test.ts`（6 件）。BOM ごとの中継、JWT の付与、クエリの許可リスト、400 / 403 の透過
- **Run**: `cd frontend && pnpm test reservations-csv-route`

### Scenario 3: frontend -> backend -> PostgreSQL（手動、実環境）
- **Setup**:
  ```bash
  docker compose -f .devcontainer/docker-compose.yml up -d
  cd backend && ./gradlew bootRun        # 別ターミナル
  cd frontend && pnpm dev                # 別ターミナル
  ```
- **Test Steps**:
  1. サインイン画面の開発専用ロール別ログインで ADMIN としてログインし、`/admin/reservations` を開く
  2. 期間とステータスを選んで「CSV ダウンロード」を押す
  3. ダウンロードしたファイルを Excel で開く
  4. MEMBER でログインし直して `/admin/reservations` を開く
- **Expected Results**:
  - ファイル名は `reservations_yyyyMMdd.csv`。Excel で日本語が文字化けしない。条件に合う予約だけが開始日時の昇順で並ぶ
  - MEMBER は 403 画面になり、サイドナビに「予約管理」が出ない
- **API だけで確かめる場合**: cognito-local の `InitiateAuth` で取得した IdToken を `Authorization: Bearer` に付け、`GET /api/reports/reservations/csv` を呼ぶ。frontend 経由は cookie `dev-id-token` に IdToken を入れて `/api/admin/reports/reservations` を呼ぶ
- **Cleanup**: 読み取り専用のためデータの後始末は不要。`bootRun` と `pnpm dev` を止める

## 実施済みの範囲
Scenario 1・2 は自動テストで成功。Scenario 3 は HTTP レベル（curl）で実施し、frontend 経由の出力が backend 直接の出力と完全一致することを確認した。ブラウザ操作と Excel での表示は未実施（Scenario 3 の手順 1〜3 の目視）。
