USE hospital_db;

-- گزارش‌های «بخش» روی بیمار (فقط افزودن؛ علائم + توضیحات)
CREATE TABLE ward_reports (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    patient_id  BIGINT      NOT NULL,
    author_id   BIGINT      NOT NULL,
    report_date DATETIME(6) NOT NULL,
    symptoms    TEXT        NOT NULL,
    notes       TEXT        NULL,

    CONSTRAINT pk_ward_reports PRIMARY KEY (id),
    CONSTRAINT fk_ward_reports_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_ward_reports_author  FOREIGN KEY (author_id)  REFERENCES users (id),
    KEY idx_ward_reports_patient (patient_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
