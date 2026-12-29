USE hospital_db;

-- ============================================================
-- قیمت داروها
--   هر دارو یک «قیمت واحد» دارد (تومان) که مبنای محاسبه‌ی هزینه‌ی نسخه است.
--   DECIMAL(12,2): تا ۱۰ رقم صحیح و ۲ رقم اعشار.
-- ============================================================

ALTER TABLE medicines
    ADD COLUMN price DECIMAL(12,2) NOT NULL DEFAULT 0.00
        COMMENT 'قیمت هر واحد (تومان)' AFTER medicine_type;

-- داروهای موجود با قیمت صفر ثبت می‌شوند؛ از صفحه‌ی «داروها ← ویرایش» قیمتشان را وارد کن.
-- (قیمت صفر مجاز است: داروی رایگان/بدون‌قیمت)

-- ---------- گزارش ----------
SELECT id,
       name,
       unit,
       medicine_type,
       stock_quantity,
       price,
       active
FROM medicines
ORDER BY name;

SELECT COUNT(*)                                        AS total_medicines,
       SUM(CASE WHEN price = 0 THEN 1 ELSE 0 END)      AS without_price
FROM medicines;

-- ---------- نمونه: قیمت پیشنهادی برای داده‌ی نمونه (§DataInitializer) ----------
-- فقط اگر داده‌ی نمونه داری و می‌خواهی قیمت‌ها خالی نمانند؛ به‌دلخواه اجرا کن:
-- UPDATE medicines SET price = 1500   WHERE name = 'استامینوفن ۵۰۰ میلی‌گرم';
-- UPDATE medicines SET price = 2000   WHERE name = 'ایبوپروفن ۴۰۰ میلی‌گرم';
-- UPDATE medicines SET price = 4500   WHERE name = 'آموکسی‌سیلین ۵۰۰ میلی‌گرم';
-- UPDATE medicines SET price = 3200   WHERE name = 'امپرازول ۲۰ میلی‌گرم';
-- UPDATE medicines SET price = 1800   WHERE name = 'متفورمین ۵۰۰ میلی‌گرم';
-- UPDATE medicines SET price = 9000   WHERE name = 'دیکلوفناک ۷۵ میلی‌گرم';
-- UPDATE medicines SET price = 35000  WHERE name = 'سرم نمکی ۰٫۹٪';
-- UPDATE medicines SET price = 28000  WHERE name = 'شربت سرماخوردگی بزرگسالان';
-- UPDATE medicines SET price = 41000  WHERE name = 'پماد سیدالامل';
