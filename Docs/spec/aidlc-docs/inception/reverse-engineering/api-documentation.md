# API Documentation

## REST APIs
### 予約一覧
- **Method**: GET
- **Path**: /api/reservations
- **Purpose**: 本人分（ADMIN は全件）をページ取得。`status` 複数指定可
- **Response**: `Page<ReservationResponse>`（12 項目）
### その他
- `POST /api/reservations`、`GET|PUT /api/reservations/{id}`、`POST /api/reservations/{id}/cancel`
- 帳票出力用の API（`/api/reports/*`）は存在しない

## Internal APIs
- `ReservationRepository` に期間（from / to）で絞る検索は無い（空き照会は Java 側で重複判定）

## Data Models
- `reservations`: id, resource_id, requester_id, start_at, end_at, purpose, attendees_count, status, created_at, updated_at
- 制約: status CHECK（DRAFT / PENDING / APPROVED / REJECTED / CANCELLED）、end_at > start_at
