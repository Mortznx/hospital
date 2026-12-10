USE hospital_db;

-- گزارش‌های «بخش» روی پرونده‌ی پزشکی (فقط افزودن؛ بدون ویرایش/حذف)
CREATE TABLE medical_record_reports (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    medical_record_id BIGINT       NOT NULL,
    author_id         BIGINT       NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    symptoms          TEXT         NOT NULL,
    notes             TEXT         NULL,

    CONSTRAINT pk_medical_record_reports PRIMARY KEY (id),
    CONSTRAINT fk_reports_record FOREIGN KEY (medical_record_id) REFERENCES medical_records (id),
    CONSTRAINT fk_reports_author FOREIGN KEY (author_id)         REFERENCES users (id),
    KEY idx_reports_record (medical_record_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;