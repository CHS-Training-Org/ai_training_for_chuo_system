# API Documentation

## REST APIs
### 予約一覧
- **Method**: GET
- **Path**: `/api/reservations`
- **Purpose**: ADMIN は全件、他ロールは本人分。`status`（複数可）で絞り込み、`Pageable`（既定 size=20）
- **Response**: `Page<ReservationResponse>`（JSON）
- 帳票系エンドポイント（`/api/reports/**`）は存在しない。`api-spec.md` にも帳票出力セクションは無い。

### 認可の前例
- `@PreAuthorize("hasRole('ADMIN')")` → 非 ADMIN は `RestAccessDeniedHandler` により 403（`{code, message}` 形式）

## Data Models
### Reservation
- **Fields**: id, resource(ManyToOne LAZY), requester(ManyToOne LAZY), startAt, endAt, purpose(255), attendeesCount, status, createdAt, updatedAt
- **Validation**: `status` は V001 の CHECK 制約と一致。日時は `LocalDateTime`（タイムゾーン無し）
