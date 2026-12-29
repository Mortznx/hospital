USE hospital_db;

CREATE TABLE patients (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    patient_code      VARCHAR(20)  NOT NULL,
    first_name        VARCHAR(50)  NOT NULL,
    last_name         VARCHAR(50)  NOT NULL,
    national_id       VARCHAR(10)  NOT NULL,
    phone_number      VARCHAR(15)  NULL,
    birth_date        DATE         NULL,
    gender            ENUM('FEMALE','MALE') NULL,
    address           VARCHAR(255) NULL,
    blood_type        VARCHAR(3)   NULL,
    emergency_contact VARCHAR(15)  NULL,
    father_name       VARCHAR(50)  NULL,
    marital_status    ENUM('SINGLE','MARRIED','DIVORCED','WIDOWED') NULL,
    birth_place       VARCHAR(100) NULL,
    companion_name    VARCHAR(100) NULL,
    registration_date DATETIME(6)  NOT NULL,
    active            BIT          NOT NULL,

    CONSTRAINT pk_patients PRIMARY KEY (id),
    CONSTRAINT uq_patients_code UNIQUE (patient_code),
    CONSTRAINT uq_patients_national_id UNIQUE (national_id),

    CONSTRAINT chk_patients_national_id CHECK (national_id REGEXP '^[0-9]{10}$'),
    CONSTRAINT chk_patients_blood_type CHECK (
        blood_type IS NULL
        OR blood_type IN ('A+','A-','B+','B-','AB+','AB-','O+','O-')
    ),

    INDEX idx_patients_name (last_name, first_name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;