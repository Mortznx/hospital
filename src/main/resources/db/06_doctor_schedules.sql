USE hospital_db;

CREATE TABLE doctor_schedules (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    doctor_id   BIGINT NOT NULL,
    day_of_week ENUM('SATURDAY','SUNDAY','MONDAY','TUESDAY',
                     'WEDNESDAY','THURSDAY','FRIDAY') NOT NULL,
    start_time  TIME(0) NOT NULL,
    end_time    TIME(0) NOT NULL,
    valid_from  DATE    NOT NULL,
    valid_until DATE    NULL,
    active      BIT     NOT NULL,

    CONSTRAINT pk_doctor_schedules PRIMARY KEY (id),
    CONSTRAINT fk_schedules_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),

    CONSTRAINT chk_schedules_time CHECK (start_time < end_time),
    CONSTRAINT chk_schedules_valid CHECK (valid_until IS NULL OR valid_until >= valid_from),

    INDEX idx_schedules_doctor_active (doctor_id, active)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;