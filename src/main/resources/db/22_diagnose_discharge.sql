USE hospital_db;

-- =====================================================================
--  اسکریپت تشخیصی «ترخیص انجام نشد» — هیچ چیزی را تغییر نمی‌دهد.
--  اگر یکی از این چهار پرس‌وجو ردیف برگرداند، علتِ خطا همان است.
-- =====================================================================

-- ۱) بیمارانی که بیش از یک بستری «فعال» دارند
--    (این حالت با Optional در ریپازیتوری «نتیجه‌ی چندگانه» می‌داد و ۵۰۰ می‌شد)
SELECT patient_id, COUNT(*) AS active_admissions
FROM admissions
WHERE status = 'ADMITTED'
GROUP BY patient_id
HAVING COUNT(*) > 1;

-- ۲) بستری «فعال»ی که تختش آزاد است (ناسازگاری داده)
--    در این حالت بستن بستری خطای «bed is already available» می‌دهد.
SELECT a.id AS admission_id, a.patient_id, a.bed_id, b.status AS bed_status, a.admission_date
FROM admissions a
         JOIN beds b ON b.id = a.bed_id
WHERE a.status = 'ADMITTED'
  AND b.status <> 'OCCUPIED';

-- ۳) تخت «مشغول»ی که هیچ بستری فعالی ندارد (ناسازگاری برعکس)
SELECT b.id AS bed_id, b.bed_number, b.status
FROM beds b
WHERE b.status = 'OCCUPIED'
  AND NOT EXISTS (SELECT 1 FROM admissions a WHERE a.bed_id = b.id AND a.status = 'ADMITTED');

-- ۴) صورت‌حساب‌هایی که بیمارشان در جدول patients نیست
--    (باعث NullPointerException در مسیر ترخیص می‌شود)
SELECT i.id AS invoice_id, i.patient_id, i.status
FROM invoices i
         LEFT JOIN patients p ON p.id = i.patient_id
WHERE p.id IS NULL;

-- ---------- اگر شماره‌ی ۲ ردیف داشت: اصلاح یک‌باره‌ی داده (اختیاری) ----------
-- UPDATE admissions a
--     JOIN beds b ON b.id = a.bed_id
-- SET a.status = 'DISCHARGED', a.discharge_date = NOW()
-- WHERE a.status = 'ADMITTED' AND b.status <> 'OCCUPIED';

-- ---------- اگر شماره‌ی ۳ ردیف داشت: آزادکردن تخت‌های بی‌بیمار (اختیاری) ----------
-- UPDATE beds b SET b.status = 'AVAILABLE'
-- WHERE b.status = 'OCCUPIED'
--   AND NOT EXISTS (SELECT 1 FROM admissions a WHERE a.bed_id = b.id AND a.status = 'ADMITTED');
