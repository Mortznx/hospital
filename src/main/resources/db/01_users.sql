USE hospital_db;

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(60)  NOT NULL,
    role          ENUM('ADMIN','RECEPTIONIST','DOCTOR','ACCOUNTANT') NOT NULL,
    enabled       BIT          NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    doctor_id     BIGINT       NULL,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_doctor_id UNIQUE (doctor_id),

    CONSTRAINT chk_users_doctor_link CHECK (
        (role = 'DOCTOR'  AND doctor_id IS NOT NULL) OR
        (role <> 'DOCTOR' AND doctor_id IS NULL)
    ),
    CONSTRAINT chk_users_bcrypt CHECK (
        CHAR_LENGTH(password_hash) = 60
        AND password_hash REGEXP '^\\$2[aby]\\$'
    ),

    INDEX idx_users_role (role)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;