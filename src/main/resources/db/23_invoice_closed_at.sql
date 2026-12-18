USE hospital_db;

-- =====================================================================
--  «بسته‌شدن صورت‌حساب بعد از ترخیص»
--
--  ستون closed_at به invoices اضافه می‌شود:
--    NULL  → صورت‌حساب باز است (حتی اگر PAID باشد، تا وقتی بیمار ترخیص نشده)
--    مقدار → تاریخ ترخیص/بسته‌شدن؛ دیگر قلم جدید پذیرفته نمی‌شود و دکمه‌ی ترخیص
--            برای آن نمایش داده نمی‌شود (سند فقط برای مشاهده/چاپ).
--
--  ⚠️ این ستون را *قبل از* اجرای برنامه‌ی جدید اجرا کن. با ddl-auto=validate
--     برنامه بدون آن بالا نمی‌آید (Schema-validation: missing column [closed_at]).
-- =====================================================================

-- ---------- ۱) افزودن ستون (idempotent) ----------
SET @has_col := (SELECT COUNT(*)
                 FROM information_schema.columns
                 WHERE table_schema = DATABASE()
                   AND table_name = 'invoices'
                   AND column_name = 'closed_at');
SET @ddl := IF(@has_col = 0,
        'ALTER TABLE invoices ADD COLUMN closed_at DATETIME(6) NULL AFTER status',
        'DO 0');
PREPARE add_col FROM @ddl;
EXECUTE add_col;
DEALLOCATE PREPARE add_col;

-- ---------- ۲) بستن صورت‌حساب‌های «تسویه‌شده‌ی بیمارانِ ترخیص‌شده» ----------
--  صورت‌حساب‌هایی که قبلاً ترخیصشان انجام شده ولی ستون تازه خالی است، یک‌بار بسته می‌شوند
--  تا رفتار صفحه‌ی آن‌ها هم مثل ترخیص‌های جدید شود (بدون این کار، دکمه‌ی «افزودن قلم»
--  روی آن‌ها می‌ماند).
UPDATE invoices i
SET i.closed_at = COALESCE(
        (SELECT MAX(a.discharge_date) FROM admissions a WHERE a.patient_id = i.patient_id),
        NOW())
WHERE i.closed_at IS NULL
  AND i.status = 'PAID'
  AND NOT EXISTS (SELECT 1
                  FROM admissions a2
                  WHERE a2.patient_id = i.patient_id
                    AND a2.status = 'ADMITTED')
  AND EXISTS (SELECT 1
              FROM admissions a3
              WHERE a3.patient_id = i.patient_id
                AND a3.status = 'DISCHARGED');

-- ---------- ۳) بررسی نتیجه ----------
SELECT i.id,
       i.patient_id,
       i.status,
       i.closed_at,
       (SELECT COUNT(*) FROM admissions a
        WHERE a.patient_id = i.patient_id AND a.status = 'ADMITTED') AS active_admissions
FROM invoices i
ORDER BY i.id DESC
LIMIT 20;
