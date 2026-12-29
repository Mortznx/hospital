USE hospital_db;

CREATE TABLE medical_records (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    patient_id     BIGINT      NOT NULL,
    doctor_id      BIGINT      NOT NULL,
    appointment_id BIGINT      NULL,
    visit_date     DATETIME(6) NOT NULL,
    symptoms       TEXT        NULL,
    medical_history TEXT       NULL,
    diagnosis      TEXT        NULL,
    doctor_notes   TEXT        NULL,

    CONSTRAINT pk_medical_records PRIMARY KEY (id),
    CONSTRAINT uq_medical_records_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_records_patient     FOREIGN KEY (patient_id)     REFERENCES patients (id),
    CONSTRAINT fk_records_doctor      FOREIGN KEY (doctor_id)      REFERENCES doctors (id),
    CONSTRAINT fk_records_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;