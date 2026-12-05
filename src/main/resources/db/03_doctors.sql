USE hospital_db;

CREATE TABLE doctors (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    medical_code   VARCHAR(20)   NOT NULL,
    first_name     VARCHAR(50)   NOT NULL,
    last_name      VARCHAR(50)   NOT NULL,
    national_id    VARCHAR(10)   NOT NULL,
    phone_number   VARCHAR(15)   NULL,
    birth_date     DATE          NULL,
    gender         ENUM('FEMALE','MALE') NULL,
    address        VARCHAR(255)  NULL,
    specialization VARCHAR(100)  NOT NULL,
    visit_fee      DECIMAL(12,2) NOT NULL,
    active         BIT           NOT NULL,
    department_id  BIGINT        NOT NULL,

    CONSTRAINT pk_doctors PRIMARY KEY (id),
    CONSTRAINT uq_doctors_medical_code UNIQUE (medical_code),
    CONSTRAINT uq_doctors_national_id UNIQUE (national_id),

    CONSTRAINT chk_doctors_national_id CHECK (national_id REGEXP '^[0-9]{10}$'),
    CONSTRAINT chk_doctors_visit_fee CHECK (visit_fee >= 0),

    INDEX idx_doctors_name (last_name, first_name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;