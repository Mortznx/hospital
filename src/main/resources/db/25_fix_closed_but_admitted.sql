USE hospital_db;

-- =====================================================================
--  تشخیص و اصلاح: صورت‌حسابِ «بسته‌شده» برای بیماری که هنوز بستری است.
--
--  این حالت با اسکریپت‌های بک‌فیل (۲۳/۲۴) یا ترتیب‌های قدیمی ساخته می‌شد و
--  نتیجه‌اش این بود که دکمه‌ی «ترخیص بیمار» در صفحه‌ی صورت‌حساب دیده نمی‌شد.
--  در نسخه‌ی جدید، نمایش دکمه به closed_at وابسته نیست؛ این اسکریپت فقط
--  داده‌ی ناسازگار را تمیز می‌کند (اختیاری ولی توصیه‌شده).
-- =====================================================================

-- ---------- ۱) گزارش: صورت‌حساب بسته‌شده برای بیمارِ بستری ----------
SELECT i.id          AS invoice_id,
       i.status,
       i.closed_at,
       p.id          AS patient_id,
       p.patient_code,
       CONCAT(p.first_name, ' ', p.last_name) AS full_name,
       a.id          AS admission_id,
       a.admission_date,
       (SELECT COUNT(*) FROM admissions a2
        WHERE a2.patient_id = p.id AND a2.status = 'ADMITTED') AS active_admissions
FROM invoices i
         JOIN patients p   ON p.id = i.patient_id
         JOIN admissions a ON a.patient_id = p.id AND a.status = 'ADMITTED'
WHERE i.closed_at IS NOT NULL
ORDER BY p.id;

-- ---------- ۲) اصلاح: برداشتن برچسب بسته‌شدن از همین صورت‌حساب‌ها ----------
--  (پرچم فعال/غیرفعال بیمار دست نمی‌خورد)
UPDATE invoices i
    JOIN admissions a ON a.patient_id = i.patient_id AND a.status = 'ADMITTED'
SET i.closed_at = NULL
WHERE i.closed_at IS NOT NULL
  AND i.status = 'PAID';

-- ---------- ۳) گزارش دوباره (باید خالی باشد) ----------
SELECT COUNT(*) AS still_inconsistent
FROM invoices i
         JOIN admissions a ON a.patient_id = i.patient_id AND a.status = 'ADMITTED'
WHERE i.closed_at IS NOT NULL;

-- ---------- ۴) برای اطمینان: بیمارانِ «فعال» که هیچ بستری فعالی ندارند ----------
SELECT p.id, p.patient_code, p.active,
       (SELECT COUNT(*) FROM admissions a WHERE a.patient_id = p.id AND a.status = 'ADMITTED') AS active_admissions
FROM patients p
WHERE p.active = 1
HAVING active_admissions = 0
ORDER BY p.id
LIMIT 50;
