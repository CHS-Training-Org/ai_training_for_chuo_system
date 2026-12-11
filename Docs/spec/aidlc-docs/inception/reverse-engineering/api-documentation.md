# API Documentation

## REST APIs

| Method | Path | 用途 |
|---|---|---|
| GET | `/api/users/me` | ログインユーザー取得 |
| POST | `/api/auth/signout` | サインアウト |
| GET | `/api/departments` | 部署一覧 |
| GET | `/api/users` | ユーザー一覧 |
| GET / POST | `/api/resources` | リソース一覧・登録 |
| GET / PUT | `/api/resources/{id}` | リソース詳細・更新 |
| PATCH | `/api/resources/{id}/status` | 有効・無効の切り替え |
| GET | `/api/resources/{id}/availability` | 空き状況照会（本課題で使う） |
| GET / POST | `/api/reservations` | 予約一覧・申請 |
| GET / PUT | `/api/reservations/{id}` | 予約詳細・更新 |
| POST | `/api/reservations/{id}/cancel` | 予約キャンセル |
| GET | `/api/approvals/pending` | 承認待ち一覧 |
| POST | `/api/approvals/{stepId}/approve`、`/reject` | 承認・却下 |

### GET /api/resources/{id}/availability
- **Purpose**: 指定期間と重なる占有済み時間帯を返す
- **Request**: クエリ `from`、`to`（いずれも必須、ISO 8601 の日時。タイムゾーンなし）
- **Response**: `OccupiedSlot[]`（`reservationId`、`startAt`、`endAt`）
- **挙動**: 期間の長さの上限や検証はない。`PENDING` と `APPROVED` の予約を取得し、半開区間 `[start, end)` の重なりでメモリ上で絞る。リソースが存在しなければ 404

## Internal APIs

### getAvailabilityAction（Server Action）
- **Methods**: `getAvailabilityAction(id: string, from: string, to: string)`
- **Return Types**: `AvailabilitySlot[]`

## Data Models

### AvailabilitySlot
- **Fields**: `reservationId`（uuid）、`startAt`（string）、`endAt`（string）
- **Validation**: Zod で形式のみ検証

詳細な API 仕様は `docs-next/docs/spec/api-spec.md`（API 仕様書）を参照。
