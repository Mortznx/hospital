USE hospital_db;

-- =====================================================================
--  اصلاح داده: بیمارانِ ترخیص‌شده‌ای که به‌خاطر «نوبت آینده» فعال مانده‌اند.
--
--  منطق قبلی: اگر بیمار نوبتِ امروز/آینده داشت، بعد از ترخیص غیرفعال نمی‌شد.
--  منطق جدید: فقط «بستریِ فعال» مانع غیرفعال‌شدن است؛ نوبت مانع نیست.
--  این اسکریپت همان اثر را روی داده‌ی موجود اعمال می‌کند. ایدمپوتنت است.
-- =====================================================================

-- ---------- ۰) پیش از اصلاح ----------
SELECT COUNT(*) AS active_before FROM patients WHERE active = 1;

SELECT p.id,
       p.patient_code,
       CONCAT(p.first_name, ' ', p.last_name)                                   AS full_name,
       (SELECT COUNT(*) FROM admissions a
        WHERE a.patient_id = p.id AND a.status = 'ADMITTED')                    AS active_admissions,
       (SELECT COUNT(*) FROM appointments ap
        WHERE ap.patient_id = p.id
          AND ap.status <> 'CANCELLED'
          AND ap.appointment_date_time >= NOW())                                AS upcoming_appointments,
       (SELECT COUNT(*) FROM admissions a2
        WHERE a2.patient_id = p.id AND a2.status = 'DISCHARGED')                AS discharged_admissions
FROM patients p
WHERE p.active = 1
ORDER BY p.id;

-- ---------- ۱) غیرفعال‌کردن بیمارانِ ترخیص‌شده‌ی بدون بستریِ فعال ----------
UPDATE patients p
SET p.active = 0
WHERE p.active = 1
  AND NOT EXISTS (SELECT 1 FROM admissions a
                  WHERE a.patient_id = p.id AND a.status = 'ADMITTED')
  AND EXISTS (SELECT 1 FROM admissions a2
              WHERE a2.patient_id = p.id AND a2.status = 'DISCHARGED');

-- ---------- ۲) پس از اصلاح ----------
SELECT COUNT(*) AS active_after FROM patients WHERE active = 1;

-- بیمارانی که هنوز فعال‌اند و بستریِ فعال دارند (باید در فهرست بستری‌ها دیده شوند)
SELECT p.id, p.patient_code, CONCAT(p.first_name, ' ', p.last_name) AS full_name
FROM patients p
WHERE p.active = 1
  AND EXISTS (SELECT 1 FROM admissions a
              WHERE a.patient_id = p.id AND a.status = 'ADMITTED')
ORDER BY p.id;

-- ---------- ۳) تشخیص: بیمارانی که بیش از یک «بستریِ فعال» دارند ----------
--  اگر بیمار بعد از ترخیص باز هم «فعال» بماند، معمولاً یک سطر ADMITTED تکراری دارد.
--  این کوئری آن‌ها را نشان می‌دهد.
SELECT p.id            AS patient_id,
       p.patient_code,
       CONCAT(p.first_name, ' ', p.last_name) AS full_name,
       COUNT(a.id)     AS active_admissions,
       GROUP_CONCAT(a.id ORDER BY a.admission_date) AS admission_ids
FROM patients p
         JOIN admissions a ON a.patient_id = p.id AND a.status = 'ADMITTED'
GROUP BY p.id, p.patient_code, p.first_name, p.last_name
HAVING COUNT(a.id) > 1
ORDER BY p.id;

--  برای بستنِ سطرهای تکراری (نگه‌داشتن جدیدترین و ترخیصِ بقیه)، بعد از دیدنِ خروجی بالا
--  این بلوک را با شناسه‌های همان بیمار اجرا کن:
--  UPDATE admissions SET status = 'DISCHARGED', discharge_date = NOW()
--  WHERE patient_id = <patient_id> AND status = 'ADMITTED' AND id <> <admission_id_to_keep>;
--  UPDATE beds SET status = 'AVAILABLE'
--  WHERE id IN (SELECT bed_id FROM admissions
--               WHERE patient_id = <patient_id> AND status = 'DISCHARGED'
--                 AND id <> <admission_id_to_keep>);
