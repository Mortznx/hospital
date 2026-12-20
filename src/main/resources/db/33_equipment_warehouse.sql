USE hospital_db;

-- ============================================================
-- انبار تجهیزات: موجودی + چرخه‌ی کامل درخواست
--   PENDING → (پرینت/کاهش موجودی) → IN_REVIEW → (تایید ارسال) → DISPATCHED
--        → (تایید دریافت بخش) → RECEIVED
--        → (عدم دریافت بخش) → NOT_RECEIVED → (ارسال مجدد) → DISPATCHED
-- ============================================================

-- ---------- ۱) موجودی کاتالوگ تجهیزات ----------
ALTER TABLE equipments
    ADD COLUMN stock_quantity INT NOT NULL DEFAULT 0 COMMENT 'موجودی انبار؛ با پرینت درخواست کسر می‌شود'
        AFTER unit;

-- موجودی اولیه برای اقلام نمونه‌ای که در 32_nurse_kardex.sql درج شده‌اند
UPDATE equipments SET stock_quantity = 100 WHERE stock_quantity = 0;

-- ---------- ۲) ستون‌های جدید چرخه‌ی انبار ----------
ALTER TABLE equipment_requests
    ADD COLUMN printed_by       BIGINT      NULL COMMENT 'کاربر انبار که درخواست را پرینت کرد' AFTER request_date,
    ADD COLUMN printed_at       DATETIME(6) NULL COMMENT 'زمان پرینت (لحظه‌ی کاهش موجودی)' AFTER printed_by,
    ADD COLUMN not_received_at  DATETIME(6) NULL COMMENT 'زمان اعلام عدم دریافت توسط بخش' AFTER delivered_at,
    ADD COLUMN dispatch_count   INT         NOT NULL DEFAULT 0 COMMENT 'تعداد ارسال‌ها (شامل ارسال مجدد)',
    ADD CONSTRAINT fk_eqreq_printed_by FOREIGN KEY (printed_by) REFERENCES users (id),
    ADD INDEX idx_eqreq_status_date (status, request_date);

-- ---------- ۳) هماهنگ‌کردن داده‌ی موجود با وضعیت‌های جدید ----------
-- در نسخه‌ی قبلی وضعیت تحویل «DELIVERED» نام داشت؛ اکنون «RECEIVED» است.
UPDATE equipment_requests SET status = 'RECEIVED' WHERE status = 'DELIVERED';

-- درخواست‌هایی که قبلاً ارسال شده‌اند، شمارنده‌ی ارسال و زمان پرینت منطقی می‌گیرند
UPDATE equipment_requests
   SET dispatch_count = 1
 WHERE dispatched_at IS NOT NULL AND dispatch_count = 0;

UPDATE equipment_requests
   SET printed_at = dispatched_at
 WHERE printed_at IS NULL AND dispatched_at IS NOT NULL;

-- ---------- گزارش ----------
SHOW COLUMNS FROM equipments;
SHOW COLUMNS FROM equipment_requests;
SELECT status, COUNT(*) AS total FROM equipment_requests GROUP BY status;
SELECT id, name, stock_quantity FROM equipments ORDER BY id;
