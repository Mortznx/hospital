USE hospital_db;

CREATE TABLE medicines (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(500) NULL,
    unit        VARCHAR(30)  NOT NULL,
    active      BIT          NOT NULL,

    CONSTRAINT pk_medicines PRIMARY KEY (id),
    CONSTRAINT uq_medicines_name UNIQUE (name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE prescriptions (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    medical_record_id BIGINT        NOT NULL,
    prescription_date DATETIME(6)   NOT NULL,
    notes             VARCHAR(1000) NULL,
    finalized         BIT           NOT NULL,

    CONSTRAINT pk_prescriptions PRIMARY KEY (id),
    CONSTRAINT fk_prescriptions_record
        FOREIGN KEY (medical_record_id) REFERENCES medical_records (id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE prescription_items (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    prescription_id BIGINT       NOT NULL,
    medicine_id     BIGINT       NOT NULL,
    dosage          VARCHAR(100) NOT NULL,
    frequency       VARCHAR(100) NOT NULL,
    duration        VARCHAR(100) NULL,
    quantity        INT          NOT NULL,
    instructions    VARCHAR(500) NULL,

    CONSTRAINT pk_prescription_items PRIMARY KEY (id),
    CONSTRAINT fk_items_prescription
        FOREIGN KEY (prescription_id) REFERENCES prescriptions (id),
    CONSTRAINT fk_items_medicine
        FOREIGN KEY (medicine_id) REFERENCES medicines (id),
    CONSTRAINT chk_items_quantity CHECK (quantity > 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;