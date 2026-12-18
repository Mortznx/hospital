-- =====================================================================
--  تشخیص و پاک‌سازی آثار باگِ «ساخت صورت‌حساب تازه هنگام مشاهده»
--
--  باگ: نسخه‌ی قبلیِ شارژ خودکار، هنگام بازکردن صورت‌حسابِ *پرداخت‌شده*
--  برای بیمارِ بستری، یک صورت‌حسابِ خالیِ تازه می‌ساخت. اگر قید یکتاییِ قدیمی
--  (uk_invoices_patient) هنوز در دیتابیس باشد، همین درج باعث خطای ۵۰۰ می‌شد.
--
--  این اسکریپت فقط گزارش می‌دهد؛ بخش پاک‌سازی در انتها اختیاری و کامنت‌شده است.
--  اجرا:  mysql -u hospital_user -p hospital_db < db/30_diagnose_invoice_500.sql
-- =====================================================================

USE hospital_db;

-- ---------- ۱) آیا قید یکتاییِ قدیمی هنوز هست؟ ----------
--  اگر این کوئری یک سطر برگرداند، db/21 اجرا نشده است؛ آن را اجرا کن:
--      mysql -u hospital_user -p hospital_db < src/main/resources/db/21_invoice_per_visit.sql
SELECT index_name, non_unique, column_name
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name   = 'invoices'
  AND index_name   = 'uk_invoices_patient';

-- ---------- ۲) صورت‌حساب‌های خالیِ باقی‌مانده از باگ ----------
SELECT i.id,
       i.patient_id,
       i.status,
       i.issue_date,
       (SELECT COUNT(*) FROM invoice_items it WHERE it.invoice_id = i.id) AS items,
       (SELECT COUNT(*) FROM payments p WHERE p.invoice_id = i.id)      AS payments
FROM invoices i
WHERE NOT EXISTS (SELECT 1 FROM invoice_items it WHERE it.invoice_id = i.id)
  AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.invoice_id = i.id)
ORDER BY i.id DESC;

-- ---------- ۳) بیمارانی که بیش از یک صورت‌حسابِ «باز» دارند ----------
SELECT patient_id, COUNT(*) AS open_invoices, GROUP_CONCAT(id ORDER BY id) AS invoice_ids
FROM invoices
WHERE status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID')
GROUP BY patient_id
HAVING COUNT(*) > 1;

-- ---------- ۴) پاک‌سازی اختیاریِ صورت‌حساب‌های خالی ----------
--  فقط صورت‌حسابِ DRAFTِ بدون قلم و بدون پرداخت حذف می‌شود.
--  قبل از اجرا، خروجی بخش ۲ را ببین؛ اگر صورت‌حساب‌های واقعیِ خالی داری، این بخش را اجرا نکن.
-- DELETE FROM invoices
-- WHERE status = 'DRAFT'
--   AND NOT EXISTS (SELECT 1 FROM invoice_items it WHERE it.invoice_id = invoices.id)
--   AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.invoice_id = invoices.id);
