USE hospital_db;

-- =====================================================================
--  اصلاح داده‌ی قدیمی: بیمارانی که قبلاً ترخیص شده‌اند ولی هنوز «فعال»اند.
--
--  علت: تا قبل از این نسخه، ترخیص از صفحه‌ی بستری پرچم active را عوض نمی‌کرد و
--  صورت‌حساب تسویه‌شده هم بسته نمی‌شد. این اسکریپت همان وضعیت را یک‌بار درست می‌کند.
--  ایدمپوتنت است: هر چند بار اجرا شود اثر اضافی ندارد.
--
--  تعریف «بیمار ترخیص‌شده‌ی بیرون از مراقبت»:
--    • هیچ بستریِ فعالی ندارد،
--    • هیچ نوبتِ لغونشده‌ی امروز/آینده ندارد،
--    • و حداقل یک بستری ترخیص‌شده دارد.
-- =====================================================================

-- ---------- ۰) پیش از اصلاح ----------
SELECT COUNT(*) AS active_before FROM patients WHERE active = 1;

SELECT COUNT(*) AS wrongly_active
FROM patients p
WHERE p.active = 1
  AND NOT EXISTS (SELECT 1 FROM admissions a
                  WHERE a.patient_id = p.id AND a.status = 'ADMITTED')
  AND NOT EXISTS (SELECT 1 FROM appointments ap
                  WHERE ap.patient_id = p.id
                    AND ap.status <> 'CANCELLED'
                    AND ap.appointment_date_time >= NOW())
  AND EXISTS (SELECT 1 FROM admissions a2
              WHERE a2.patient_id = p.id AND a2.status = 'DISCHARGED');

-- ---------- ۱) غیرفعال‌کردن پرونده‌ی بیمارانِ ترخیص‌شده‌ی بیرون از مراقبت ----------
UPDATE patients p
SET p.active = 0
WHERE p.active = 1
  AND NOT EXISTS (SELECT 1 FROM admissions a
                  WHERE a.patient_id = p.id AND a.status = 'ADMITTED')
  AND NOT EXISTS (SELECT 1 FROM appointments ap
                  WHERE ap.patient_id = p.id
                    AND ap.status <> 'CANCELLED'
                    AND ap.appointment_date_time >= NOW())
  AND EXISTS (SELECT 1 FROM admissions a2
              WHERE a2.patient_id = p.id AND a2.status = 'DISCHARGED');

-- ---------- ۲) بستن صورت‌حساب‌های تسویه‌شده‌ی همان بیماران ----------
UPDATE invoices i
SET i.closed_at = COALESCE(
        (SELECT MAX(a.discharge_date) FROM admissions a WHERE a.patient_id = i.patient_id),
        NOW())
WHERE i.closed_at IS NULL
  AND i.status = 'PAID'
  AND NOT EXISTS (SELECT 1 FROM admissions a2
                  WHERE a2.patient_id = i.patient_id AND a2.status = 'ADMITTED')
  AND EXISTS (SELECT 1 FROM admissions a3
              WHERE a3.patient_id = i.patient_id AND a3.status = 'DISCHARGED');

-- ---------- ۳) پس از اصلاح ----------
SELECT COUNT(*) AS active_after FROM patients WHERE active = 1;

SELECT p.id, p.patient_code, p.national_id,
       CONCAT(p.first_name, ' ', p.last_name) AS full_name,
       p.active
FROM patients p
WHERE NOT EXISTS (SELECT 1 FROM admissions a
                  WHERE a.patient_id = p.id AND a.status = 'ADMITTED')
ORDER BY p.id
LIMIT 50;
