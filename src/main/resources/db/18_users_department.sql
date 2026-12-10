USE hospital_db;

-- اتصال حساب پذیرش («اکانت بخش») به یک بخش مشخص.
-- فقط برای پذیرش معنی دارد؛ NULL یعنی بدون محدودیت بخش (رفتار قبلی).
ALTER TABLE users
    ADD COLUMN department_id BIGINT NULL AFTER doctor_id,
    ADD CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments (id),
    ADD KEY idx_users_department (department_id);
