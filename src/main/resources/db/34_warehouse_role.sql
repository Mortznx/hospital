USE hospital_db;

-- ============================================================
-- افزودن نقش «انباردار» به ستون ENUM نقش کاربران
--   بدون این مهاجرت، ساخت حساب انباردار با خطای
--   «Data truncated for column 'role'» (۵۰۰) شکست می‌خورد.
-- ============================================================

-- فهرست کامل نقش‌ها: NURSE از مهاجرت ۳۱ و WAREHOUSE از این مهاجرت
ALTER TABLE users
    MODIFY COLUMN role ENUM('ADMIN','RECEPTIONIST','DOCTOR','ACCOUNTANT','PHARMACY','NURSE','WAREHOUSE')
        NOT NULL;

-- گزارش: باید هر هفت نقش را ببینید
SHOW COLUMNS FROM users LIKE 'role';
SELECT role, COUNT(*) AS total FROM users GROUP BY role;
