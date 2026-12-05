ALTER TABLE doctors
    ADD CONSTRAINT chk_doctors_national_id CHECK (national_id REGEXP '^[0-9]{10}$'),
    ADD CONSTRAINT chk_doctors_fee         CHECK (visit_fee >= 0);

CREATE INDEX idx_doctors_name ON doctors (last_name, first_name);

