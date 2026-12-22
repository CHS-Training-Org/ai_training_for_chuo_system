-- 繰り返し予約: reservations に繰り返し設定のカラムを追加する
-- H2 PostgreSQL 互換モードで動作する SQL のみ使用（jsonb・gen_random_uuid 等の PostgreSQL 固有機能は使用しない）
-- 既存の予約は recurrence_type = 'NONE'、recurrence_until = NULL になり、データは変更されない

ALTER TABLE reservations ADD COLUMN recurrence_type VARCHAR(20) NOT NULL DEFAULT 'NONE';
ALTER TABLE reservations ADD COLUMN recurrence_until DATE;
ALTER TABLE reservations
    ADD CONSTRAINT chk_reservations_recurrence_type
    CHECK (recurrence_type IN ('NONE', 'WEEKLY', 'MONTHLY'));
