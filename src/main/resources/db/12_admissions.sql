USE hospital_db;

CREATE TABLE admissions (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    patient_id       BIGINT       NOT NULL,
    bed_id           BIGINT       NOT NULL,
    admission_date   DATETIME(6)  NOT NULL,
    discharge_date   DATETIME(6)  NULL,
    admission_reason VARCHAR(500) NOT NULL,
    status           ENUM('ADMITTED','DISCHARGED') NOT NULL,
    active_bed_id    BIGINT GENERATED ALWAYS AS (
                         CASE WHEN status = 'ADMITTED' THEN bed_id ELSE NULL END
                     ) STORED,
    active_patient_id BIGINT GENERATED ALWAYS AS (
                         CASE WHEN status = 'ADMITTED' THEN patient_id ELSE NULL END
                     ) STORED,

    CONSTRAINT pk_admissions PRIMARY KEY (id),
    CONSTRAINT fk_admissions_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_admissions_bed     FOREIGN KEY (bed_id)     REFERENCES beds (id),

    CONSTRAINT uq_admissions_active_bed     UNIQUE (active_bed_id),
    CONSTRAINT uq_admissions_active_patient UNIQUE (active_patient_id),

    CONSTRAINT chk_admissions_dates CHECK (
        discharge_date IS NULL OR discharge_date > admission_date
    ),
    CONSTRAINT chk_admissions_status CHECK (
        (status = 'ADMITTED'   AND discharge_date IS NULL) OR
        (status = 'DISCHARGED' AND discharge_date IS NOT NULL)
    ),

    INDEX idx_admissions_status (status),
    INDEX idx_admissions_admission_date (admission_date),
    INDEX idx_admissions_discharge_date (discharge_date)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;