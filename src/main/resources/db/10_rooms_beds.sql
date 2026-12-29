USE hospital_db;

CREATE TABLE rooms (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    room_number   VARCHAR(20) NOT NULL,
    department_id BIGINT      NOT NULL,
    floor         INT         NOT NULL,
    room_type     ENUM('GENERAL','PRIVATE','ICU','EMERGENCY','OPERATING') NOT NULL,

    CONSTRAINT pk_rooms PRIMARY KEY (id),
    CONSTRAINT uq_rooms_number UNIQUE (room_number),
    CONSTRAINT fk_rooms_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE beds (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    room_id    BIGINT      NOT NULL,
    bed_number VARCHAR(10) NOT NULL,
    status     ENUM('AVAILABLE','OCCUPIED','MAINTENANCE') NOT NULL,
    version    BIGINT      NOT NULL,

    CONSTRAINT pk_beds PRIMARY KEY (id),
    CONSTRAINT uq_beds_room_number UNIQUE (room_id, bed_number),
    CONSTRAINT fk_beds_room FOREIGN KEY (room_id) REFERENCES rooms (id),

    INDEX idx_beds_status (status)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;