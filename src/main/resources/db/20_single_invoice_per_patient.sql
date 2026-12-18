USE hospital_db;

-- =====================================================================
--  یک صورت‌حساب برای هر بیمار
--  بیمار نمی‌تواند چند صورت‌حساب داشته باشد؛ اقلام بعدی به همان
--  صورت‌حسابِ موجود اضافه می‌شوند (منطق در Invoice / InvoiceService).
--  قبل از اجرا: بکاپ بگیر. مرحله‌ی ۰ فقط گزارش است و چیزی را تغییر نمی‌دهد.
-- =====================================================================

-- ---------- ۰) گزارش بیمارانی که الان بیشتر از یک صورت‌حساب دارند ----------
SELECT i.patient_id,
       COUNT(*)                             AS invoice_count,
       GROUP_CONCAT(i.id ORDER BY i.id)     AS invoice_ids,
       GROUP_CONCAT(i.status ORDER BY i.id) AS statuses
FROM invoices i
GROUP BY i.patient_id
HAVING COUNT(*) > 1;

-- ---------- ۱) نقشه‌ی ادغام: قدیمی‌ترین صورت‌حساب هر بیمار باقی می‌ماند ----------
CREATE TEMPORARY TABLE invoice_merge_map AS
SELECT i.id AS duplicate_id, k.keep_id
FROM invoices i
         JOIN (SELECT patient_id, MIN(id) AS keep_id FROM invoices GROUP BY patient_id) k
              ON k.patient_id = i.patient_id
WHERE i.id <> k.keep_id;

SELECT * FROM invoice_merge_map;   -- قبل از ادامه نگاه کن

-- ---------- ۲) اقلام و پرداخت‌ها به صورت‌حسابِ باقی‌مانده منتقل می‌شوند ----------
UPDATE invoice_items ii
    JOIN invoice_merge_map m ON ii.invoice_id = m.duplicate_id
SET ii.invoice_id = m.keep_id;

UPDATE payments p
    JOIN invoice_merge_map m ON p.invoice_id = m.duplicate_id
SET p.invoice_id = m.keep_id;

-- ---------- ۳) صورت‌حساب‌های تکراری (خالی‌شده) حذف می‌شوند ----------
DELETE i
FROM invoices i
         JOIN invoice_merge_map m ON i.id = m.duplicate_id;

DROP TEMPORARY TABLE invoice_merge_map;

-- ---------- ۴) وضعیت صورت‌حساب‌های باقی‌مانده بازمحاسبه می‌شود ----------
--  (چون اقلام/پرداخت‌های دیگری به آن‌ها اضافه شده است؛ DRAFT و CANCELLED دست نمی‌خورند)
UPDATE invoices i
    JOIN (SELECT x.id,
                 COALESCE(it.total, 0) AS total_amount,
                 COALESCE(py.paid, 0)  AS paid_amount
          FROM invoices x
                   LEFT JOIN (SELECT invoice_id, SUM(quantity * unit_price) AS total
                              FROM invoice_items GROUP BY invoice_id) it ON it.invoice_id = x.id
                   LEFT JOIN (SELECT invoice_id, SUM(amount) AS paid
                              FROM payments GROUP BY invoice_id) py ON py.invoice_id = x.id) t
    ON t.id = i.id
SET i.status = CASE
                   WHEN t.total_amount <= t.paid_amount THEN 'PAID'
                   WHEN t.paid_amount > 0 THEN 'PARTIALLY_PAID'
                   ELSE 'ISSUED'
    END
WHERE i.status IN ('ISSUED', 'PARTIALLY_PAID', 'PAID');

-- ---------- ۵) قید یکتایی: از این پس هر بیمار فقط یک صورت‌حساب ----------
--  اگر دیتابیس را از صفر می‌سازی، همین قید را در 13_invoices.sql هم داخل CREATE TABLE بگذار
--  (UNIQUE KEY uk_invoices_patient (patient_id)) تا این مرحله کاری برای انجام دادن نداشته باشد.
--  این بلوک idempotent است: اگر قید از قبل باشد خطا نمی‌دهد.
SET @has_uk := (SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = 'invoices'
                  AND index_name = 'uk_invoices_patient');
SET @ddl := IF(@has_uk = 0,
        'ALTER TABLE invoices ADD CONSTRAINT uk_invoices_patient UNIQUE (patient_id)',
        'SELECT ''uk_invoices_patient already exists'' AS result');
PREPARE add_uk FROM @ddl;
EXECUTE add_uk;
DEALLOCATE PREPARE add_uk;

-- ---------- ۶) بررسی نهایی: باید ۰ باشد ----------
SELECT COUNT(*) AS duplicate_patients
FROM (SELECT patient_id FROM invoices GROUP BY patient_id HAVING COUNT(*) > 1) d;
