ALTER TABLE users
    -- فقط کاربر پزشک می‌تواند به یک Doctor وصل باشد (همان قانون User.linkDoctorProfile)
    ADD CONSTRAINT chk_users_doctor_role   CHECK (doctor_id IS NULL OR role = 'DOCTOR'),
    -- فقط هش BCrypt؛ رمز خام هرگز ذخیره نشود (۶۰ کاراکتر، شروع با $2a$ یا $2b$ یا $2y$)
    ADD CONSTRAINT chk_users_password_hash CHECK (password_hash REGEXP '^[$]2[aby][$][0-9]{2}[$].{53}$');

CREATE INDEX idx_users_role ON users (role);   -- existsByRole