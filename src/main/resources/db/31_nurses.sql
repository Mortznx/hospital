USE hospital_db;

-- ============================================================
-- ماژول پرستاری
--   ۱) نقش جدید کاربر: NURSE
--   ۲) جدول nurses: پروفایل پرستار (کد ملی، بخش، شماره نظام، شیفت)
--   ۳) admissions.nurse_id: پرستار مسئول هر بستری (انتخاب هنگام بستری)
-- ============================================================

-- ---------- ۱) نقش جدید ----------
ALTER TABLE users
    MODIFY COLUMN role ENUM('ADMIN','RECEPTIONIST','DOCTOR','ACCOUNTANT','PHARMACY','NURSE')
        NOT NULL;

-- ---------- ۲) پرستارها ----------
CREATE TABLE nurses (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    user_id        BIGINT       NOT NULL COMMENT 'حساب کاربری پرستار (ساخته‌شده در صفحه‌ی کاربران)',
    first_name     VARCHAR(100) NOT NULL,
    last_name      VARCHAR(100) NOT NULL,
    national_id    VARCHAR(10)  NOT NULL COMMENT 'کد ملی',
    phone_number   VARCHAR(20)  NULL,
    license_number VARCHAR(30)  NOT NULL COMMENT 'شماره نظام پرستاری',
    department_id  BIGINT       NOT NULL,
    shift_type     VARCHAR(20)  NOT NULL DEFAULT 'MORNING' COMMENT 'MORNING/EVENING/NIGHT',
    active         BIT          NOT NULL DEFAULT b'1',
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NOT NULL,

    CONSTRAINT pk_nurses PRIMARY KEY (id),
    CONSTRAINT uq_nurses_user UNIQUE (user_id),
    CONSTRAINT uq_nurses_national_id UNIQUE (national_id),
    CONSTRAINT uq_nurses_license UNIQUE (license_number),
    CONSTRAINT fk_nurses_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_nurses_department FOREIGN KEY (department_id) REFERENCES departments (id),
    INDEX idx_nurses_department (department_id, active)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- ---------- ۳) پرستار مسئول بستری ----------
ALTER TABLE admissions
    ADD COLUMN nurse_id BIGINT NULL COMMENT 'پرستار مسئول (انتخاب هنگام بستری)' AFTER bed_id,
    ADD INDEX idx_admissions_nurse (nurse_id, status),
    ADD CONSTRAINT fk_admissions_nurse FOREIGN KEY (nurse_id) REFERENCES nurses (id);

-- ---------- گزارش ----------
SHOW COLUMNS FROM nurses;
SELECT COUNT(*) AS nurses FROM nurses;
SELECT id, patient_id, bed_id, nurse_id, status FROM admissions ORDER BY id DESC LIMIT 10;
