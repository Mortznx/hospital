ALTER TABLE patients
    ADD CONSTRAINT chk_patients_national_id CHECK (national_id REGEXP '^[0-9]{10}$'),
    ADD CONSTRAINT chk_patients_blood_type  CHECK (blood_type IS NULL OR blood_type REGEXP '^(A|B|AB|O)[+-]$');

CREATE INDEX idx_patients_name ON patients (last_name, first_name);   -- مرتب‌سازی فهرست