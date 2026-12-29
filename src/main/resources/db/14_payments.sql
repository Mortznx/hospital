USE hospital_db;

CREATE TABLE payments (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    invoice_id            BIGINT        NOT NULL,
    amount                DECIMAL(12,2) NOT NULL,
    payment_date          DATETIME(6)   NOT NULL,
    payment_method        ENUM('CASH','CARD','TRANSFER') NOT NULL,
    transaction_reference VARCHAR(50)   NULL,

    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uq_payments_reference UNIQUE (transaction_reference),
    CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id),
    CONSTRAINT chk_payments_amount CHECK (amount > 0),

    INDEX idx_payments_date (payment_date)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;