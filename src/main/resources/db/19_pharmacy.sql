USE hospital_db;

-- ============================================================
-- ماژول داروخانه (Pharmacy)
--   ۱) داروها: سال ساخت، موجودی و نوع (شکل دارویی)
--   ۲) نسخه‌های تجویزی: علامت «چاپ‌شده» (چاپ = تحویل و کسر موجودی)
--   ۳) اقلام نسخه: توضیحات اجباری؛ حذف dosage/frequency/duration
--   ۴) نقش جدید کاربر: PHARMACY (داروخانه)
-- ============================================================

-- ---------- ۱) جدول داروها ----------

ALTER TABLE medicines
    ADD COLUMN manufacture_year INT NULL COMMENT 'سال ساخت (میلادی)' AFTER unit,
    ADD COLUMN stock_quantity   INT NOT NULL DEFAULT 0 COMMENT 'موجودی فعلی انبار' AFTER manufacture_year,
    ADD COLUMN medicine_type    VARCHAR(30) NOT NULL DEFAULT 'OTHER' COMMENT 'شکل دارویی (enum MedicineType)' AFTER stock_quantity,
    ADD COLUMN version          BIGINT NOT NULL DEFAULT 0 COMMENT 'قفل هم‌زمانی JPA @Version' AFTER medicine_type,
    ADD CONSTRAINT chk_medicines_stock CHECK (stock_quantity >= 0);

-- داروهای ثبت‌شده‌ی قبلی سال ساخت ندارند؛ سال جاری برای آن‌ها ثبت می‌شود
UPDATE medicines SET manufacture_year = YEAR(CURDATE()) WHERE manufacture_year IS NULL;

-- نوع دارو برای رکوردهای قدیمی را از واحد/نام حدس می‌زنیم (best-effort؛ در صورت نیاز اصلاح کنید)
UPDATE medicines SET medicine_type = 'TABLET'     WHERE medicine_type = 'OTHER' AND (unit LIKE '%قرص%' OR name LIKE '%قرص%');
UPDATE medicines SET medicine_type = 'CAPSULE'    WHERE medicine_type = 'OTHER' AND (unit LIKE '%کپسول%' OR name LIKE '%کپسول%');
UPDATE medicines SET medicine_type = 'SYRUP'      WHERE medicine_type = 'OTHER' AND (unit LIKE '%شربت%' OR name LIKE '%شربت%');
UPDATE medicines SET medicine_type = 'INJECTION'  WHERE medicine_type = 'OTHER' AND (unit LIKE '%آمپول%' OR unit LIKE '%سرنگ%' OR name LIKE '%آمپول%');
UPDATE medicines SET medicine_type = 'DROPS'      WHERE medicine_type = 'OTHER' AND unit LIKE '%قطره%';
UPDATE medicines SET medicine_type = 'OINTMENT'   WHERE medicine_type = 'OTHER' AND unit LIKE '%پماد%';

-- ---------- ۲) جدول نسخه‌ها: ردیابی چاپ ----------

ALTER TABLE prescriptions
    ADD COLUMN printed    BIT NOT NULL DEFAULT b'0' COMMENT 'با چاپ نسخه، موجودی کسر می‌شود (فقط یک‌بار)' AFTER finalized,
    ADD COLUMN printed_at DATETIME(6) NULL AFTER printed,
    ADD COLUMN printed_by VARCHAR(100) NULL AFTER printed_at;

-- ---------- ۳) اقلام نسخه: ساده‌سازی به (دارو، تعداد، توضیحات اجباری) ----------

UPDATE prescription_items SET instructions = '—' WHERE instructions IS NULL OR TRIM(instructions) = '';

ALTER TABLE prescription_items
    MODIFY dosage       VARCHAR(100) NULL,
    MODIFY frequency    VARCHAR(100) NULL,
    MODIFY duration     VARCHAR(100) NULL,
    MODIFY instructions VARCHAR(500) NOT NULL;

-- ستون‌های قدیمی دیگر استفاده نمی‌شوند؛ برای یک‌دست شدن، حذفش می‌کنیم
ALTER TABLE prescription_items
    DROP COLUMN dosage,
    DROP COLUMN frequency,
    DROP COLUMN duration;

-- ---------- ۴) نقش جدید کاربر: PHARMACY ----------

ALTER TABLE users
    MODIFY COLUMN role ENUM('ADMIN','RECEPTIONIST','DOCTOR','ACCOUNTANT','PHARMACY') NOT NULL;

-- نکته: قفل چاپ به ترتیب «ردیف نسخه ← ردیف‌های دارو» گرفته می‌شود؛ ترتیب ثابت از deadlock جلوگیری می‌کند.
