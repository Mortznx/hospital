USE hospital_db;

-- =====================================================================
--  یک صورت‌حساب «باز» برای هر مراجعه + امکان ترخیص بعد از تسویه
--
--  ۱) قید یکتایی قبلی (uk_invoices_patient) برداشته می‌شود تا بعد از تسویه‌ی
--     صورت‌حساب، مراجعه‌ی بعدیِ همان بیمار بتواند صورت‌حساب تازه بگیرد و
--     تاریخچه (صورت‌حساب‌های پرداخت‌شده) دست‌نخورده بماند.
--  ۲) به‌جای آن یک ایندکس معمولی روی patient_id گذاشته می‌شود.
--  ۳) «در هر لحظه فقط یک صورت‌حساب باز برای هر بیمار» را برنامه تضمین می‌کند
--     (InvoiceService.openPatientInvoice با قفل ردیف بیمار).
--
--  هیچ ستونی اضافه/حذف نمی‌شود و داده‌ای تغییر نمی‌کند.
-- =====================================================================

-- ---------- ۱) حذف قید یکتایی (اگر وجود داشته باشد) ----------
SET @has_uk := (SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = 'invoices'
                  AND index_name = 'uk_invoices_patient');
SET @ddl_drop := IF(@has_uk > 0,
        'ALTER TABLE invoices DROP INDEX uk_invoices_patient',
        'DO 0');
PREPARE drop_uk FROM @ddl_drop;
EXECUTE drop_uk;
DEALLOCATE PREPARE drop_uk;

-- ---------- ۲) ایندکس معمولی روی patient_id ----------
SET @has_idx := (SELECT COUNT(*)
                 FROM information_schema.statistics
                 WHERE table_schema = DATABASE()
                   AND table_name = 'invoices'
                   AND index_name = 'idx_invoices_patient');
SET @ddl_idx := IF(@has_idx = 0,
        'CREATE INDEX idx_invoices_patient ON invoices (patient_id)',
        'DO 0');
PREPARE add_idx FROM @ddl_idx;
EXECUTE add_idx;
DEALLOCATE PREPARE add_idx;

-- ---------- ۳) بررسی: هیچ بیماری نباید بیش از یک صورت‌حساب «باز» داشته باشد ----------
SELECT patient_id, COUNT(*) AS open_invoices
FROM invoices
WHERE status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID')
GROUP BY patient_id
HAVING COUNT(*) > 1;

-- ---------- ۴) مرور کلی: چند صورت‌حساب برای هر بیمار (تاریخچه حفظ شده است) ----------
SELECT i.patient_id,
       COUNT(*)                          AS total_invoices,
       SUM(i.status = 'PAID')            AS paid,
       SUM(i.status = 'CANCELLED')       AS cancelled,
       SUM(i.status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID')) AS open_invoices
FROM invoices i
GROUP BY i.patient_id
ORDER BY total_invoices DESC
LIMIT 20;

-- ---------- ۵) بیماران تسویه‌شده‌ای که هنوز بستری‌شان باز است (کاندیدای ترخیص) ----------
SELECT p.id, p.first_name, p.last_name, p.national_id,
       i.id AS invoice_id, i.status AS invoice_status,
       a.id AS admission_id, a.admission_date
FROM invoices i
         JOIN patients p ON p.id = i.patient_id
         JOIN admissions a ON a.patient_id = p.id AND a.status = 'ADMITTED'
WHERE i.status = 'PAID'
ORDER BY p.id;
