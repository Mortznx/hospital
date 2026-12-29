USE hospital_db;

CREATE TABLE appointments (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    patient_id            BIGINT       NOT NULL,
    doctor_id             BIGINT       NOT NULL,
    appointment_date_time DATETIME(6)  NOT NULL,
    end_date_time         DATETIME(6)  NULL,
    status                ENUM('PENDING','CONFIRMED','COMPLETED','CANCELLED','NO_SHOW') NOT NULL,
    reason                VARCHAR(500) NOT NULL,
    cancellation_reason   VARCHAR(500) NULL,
    created_at            DATETIME(6)  NOT NULL,
    active_slot           TINYINT GENERATED ALWAYS AS (
                              CASE WHEN status IN ('PENDING','CONFIRMED') THEN 1 ELSE NULL END
                          ) STORED,

    CONSTRAINT pk_appointments PRIMARY KEY (id),
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appointments_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors (id),

    CONSTRAINT uq_appointments_doctor_slot
        UNIQUE (doctor_id, appointment_date_time, active_slot),
    CONSTRAINT uq_appointments_patient_slot
        UNIQUE (patient_id, appointment_date_time, active_slot),

    CONSTRAINT chk_appointments_end CHECK (
        end_date_time IS NULL OR end_date_time > appointment_date_time
    ),

    INDEX idx_appointments_doctor_time (doctor_id, appointment_date_time),
    INDEX idx_appointments_status_time (status, appointment_date_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;