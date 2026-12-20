USE hospital_db;

-- ============================================================
-- کاردکس پرستاری: درخواست تجهیزات + کاتالوگ تجهیزات
--   (دستور پزشک پرستار در همان medical_records ذخیره می‌شود و جدول جدیدی ندارد)
-- ============================================================

-- ---------- ۱) کاتالوگ تجهیزات ----------
-- توجه: این جدول فقط «کاتالوگ» است (نام و واحد). موجودیت «موجودی انبار» و نقش
-- «انباردار» در دور بعدی ساخته می‌شود و تعداد موجودی از همان‌جا مدیریت خواهد شد.
CREATE TABLE equipments (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(120) NOT NULL,
    unit       VARCHAR(30)  NULL COMMENT 'واحد شمارش: عدد، ست، بسته، ...',
    active     BIT          NOT NULL DEFAULT b'1',
    version    BIGINT       NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL,

    CONSTRAINT pk_equipments PRIMARY KEY (id),
    CONSTRAINT uq_equipments_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- چند قلم نمونه تا فرم «درخواست تجهیزات» از ابتدا قابل استفاده باشد
INSERT INTO equipments (name, unit, active, version, created_at) VALUES
    ('سرم‌تراپی', 'ست', b'1', 0, NOW(6)),
    ('پالس اکسیمتر', 'عدد', b'1', 0, NOW(6)),
    ('فشارسنج دیجیتال', 'عدد', b'1', 0, NOW(6)),
    ('ترمومتر دیجیتال', 'عدد', b'1', 0, NOW(6)),
    ('کپسول اکسیژن', 'عدد', b'1', 0, NOW(6)),
    ('ساکشن', 'عدد', b'1', 0, NOW(6)),
    ('تخت بیمارستانی', 'عدد', b'1', 0, NOW(6)),
    ('وینیل دستکش', 'بسته', b'1', 0, NOW(6)),
    ('ماسک جراحی', 'بسته', b'1', 0, NOW(6)),
    ('سرنگ ۵ سی‌سی', 'بسته', b'1', 0, NOW(6));

-- ---------- ۲) درخواست تجهیزات ----------
CREATE TABLE equipment_requests (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    patient_id     BIGINT      NOT NULL COMMENT 'بیماری که تجهیزات برای او درخواست شده',
    nurse_id       BIGINT      NOT NULL COMMENT 'پرستار درخواست‌دهنده',
    department_id  BIGINT      NOT NULL COMMENT 'بخش درخواست‌دهنده (بخش پرستار در لحظه‌ی ثبت)',
    request_date   DATETIME(6) NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / DISPATCHED / DELIVERED',
    dispatched_by  BIGINT      NULL COMMENT 'کاربر انبار که ارسال را تایید کرد',
    dispatched_at  DATETIME(6) NULL COMMENT 'زمان تایید ارسال توسط انبار',
    delivered_by   BIGINT      NULL COMMENT 'کاربر پرستار که تحویل را تایید کرد',
    delivered_at   DATETIME(6) NULL COMMENT 'زمان تایید تحویل توسط پرستار',
    version        BIGINT      NOT NULL DEFAULT 0,

    CONSTRAINT pk_equipment_requests PRIMARY KEY (id),
    CONSTRAINT fk_eqreq_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_eqreq_nurse FOREIGN KEY (nurse_id) REFERENCES nurses (id),
    CONSTRAINT fk_eqreq_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_eqreq_dispatched_by FOREIGN KEY (dispatched_by) REFERENCES users (id),
    CONSTRAINT fk_eqreq_delivered_by FOREIGN KEY (delivered_by) REFERENCES users (id),
    INDEX idx_eqreq_nurse (nurse_id, request_date),
    INDEX idx_eqreq_patient (patient_id, request_date),
    INDEX idx_eqreq_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------- ۳) اقلام درخواست ----------
CREATE TABLE equipment_request_items (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    request_id   BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    quantity     INT    NOT NULL DEFAULT 1,

    CONSTRAINT pk_equipment_request_items PRIMARY KEY (id),
    CONSTRAINT fk_eqitem_request FOREIGN KEY (request_id) REFERENCES equipment_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_eqitem_equipment FOREIGN KEY (equipment_id) REFERENCES equipments (id),
    INDEX idx_eqitem_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------- گزارش ----------
SHOW COLUMNS FROM equipments;
SHOW COLUMNS FROM equipment_requests;
SHOW COLUMNS FROM equipment_request_items;
SELECT COUNT(*) AS equipments FROM equipments;
