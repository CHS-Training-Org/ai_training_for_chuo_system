# Integration Test Instructions

## Purpose

カレンダー（frontend）が backend の `GET /api/resources/{id}/availability` と予約申請フォームに正しくつながることを、実際の画面で確かめる。

## Test Scenarios

### Scenario 1: ブラウザでの手動確認（26 ケース）

- **Description**: 表示、週表示の枠、期間移動と表示切替、URL の直接指定、無効なリソースとロール、操作性
- **Setup**: `browser-test-cases.md` の「事前準備」（サービスの起動、seed、テストデータ D1〜D5）
- **Test Steps**: `browser-test-cases.md` の TC-01〜TC-26
- **Expected Results**: 各ケースの期待結果
- **Cleanup**: 作成した予約をマイ予約一覧からキャンセルし、無効にしたリソースを有効に戻す
- **実施結果**: 学習者がブラウザで確認し、「問題ないように見えた」と報告した（個別ケースの結果は未記入）

### Scenario 2: 既存の E2E（回帰）

- **Description**: `frontend/tests/e2e/reservation-request.spec.ts`（予約申請フォームの E2E）。今回、`ReservationForm` と `reservations/new/page.tsx` を変更したため、回帰確認の対象
- **Setup**: サービスを起動し、E2E 用の認証を準備する（`playwright.config.ts` と `tests/e2e/auth.setup.ts`）
- **実施結果**: このステージでは未実行（作業コンテナから backend と frontend に接続できないため）

## Run Integration Tests

### 1. Start Required Services

```bash
docker compose -f .devcontainer/docker-compose.yml up -d
cd frontend && pnpm dev
```

### 2. Execute

```bash
cd frontend
pnpm test:e2e
```

### 3. Cleanup

```bash
docker compose -f .devcontainer/docker-compose.yml down
```
