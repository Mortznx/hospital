USE hospital_db;

-- ============================================================
-- تعرفه‌های پایه + شارژ خودکار صورت‌حساب
--   ۱) جدول tariffs: قیمت‌های پایه‌ای که فقط مدیر سیستم تعیین می‌کند
--   ۲) دو ستون روی invoice_items: منشأ قلم و شناسه‌ی مرجع
--      (برای اینکه محاسبه‌ی خودکار قلم تکراری نسازد)
-- ============================================================

-- ---------- ۱) تعرفه‌های پایه ----------
CREATE TABLE tariffs (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    code       VARCHAR(40)    NOT NULL COMMENT 'کد ثابت تعرفه (VISIT/ADMISSION_BASE/INPATIENT_DAY/…)',
    title      VARCHAR(150)   NOT NULL COMMENT 'عنوان نمایشی',
    amount     DECIMAL(12,2)  NOT NULL DEFAULT 0.00 COMMENT 'مبلغ (تومان)',
    active     BIT            NOT NULL DEFAULT b'1' COMMENT 'تعرفه‌ی غیرفعال = صفر حساب می‌شود',
    updated_at DATETIME(6)    NULL,
    version    BIGINT         NOT NULL DEFAULT 0,

    CONSTRAINT pk_tariffs PRIMARY KEY (id),
    CONSTRAINT uq_tariffs_code UNIQUE (code),
    CONSTRAINT chk_tariffs_amount CHECK (amount >= 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- سه تعرفه‌ی سیستمی (کدشان ثابت است؛ مبلغ/عنوان قابل تغییر)
-- مبلغ‌های اولیه صفر است تا مدیر خودش قیمت بگذارد:
INSERT INTO tariffs (code, title, amount, active, updated_at) VALUES
    ('VISIT',          'ویزیت سرپایی (هنگام ثبت نوبت)', 0.00, b'1', NOW(6)),
    ('ADMISSION_BASE', 'پایه‌ی بستری (هنگام بستری کردن)', 0.00, b'1', NOW(6)),
    ('INPATIENT_DAY',  'اقامت شبانه‌ی بستری (هر شب)',     0.00, b'1', NOW(6))
ON DUPLICATE KEY UPDATE code = code;

-- ---------- ۲) منشأ اقلام صورت‌حساب ----------
ALTER TABLE invoice_items
    ADD COLUMN source VARCHAR(30) NOT NULL DEFAULT 'MANUAL'
        COMMENT 'MANUAL/APPOINTMENT/ADMISSION/INPATIENT_DAYS/PRESCRIPTION' AFTER unit_price,
    ADD COLUMN reference_id BIGINT NULL
        COMMENT 'شناسه‌ی نوبت/بستری/نسخه برای جلوگیری از قلم تکراری' AFTER source,
    ADD INDEX idx_invoice_items_source (invoice_id, source, reference_id);

-- ---------- گزارش ----------
SELECT id, code, title, amount, active, updated_at FROM tariffs ORDER BY code;

SELECT source, COUNT(*) AS items
FROM invoice_items
GROUP BY source
ORDER BY source;

