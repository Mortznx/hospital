-- باید موفق شود
INSERT INTO users (username, password_hash, role, enabled, created_at, doctor_id)
VALUES ('test_admin',
        '$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0',
        'ADMIN', 1, NOW(6), NULL);

-- باید خطا بدهد (رمز هش نیست)
INSERT INTO users (username, password_hash, role, enabled, created_at, doctor_id)
VALUES ('test_bad', '123456', 'ADMIN', 1, NOW(6), NULL);

-- باید خطا بدهد (نقش DOCTOR بدون doctor_id)
INSERT INTO users (username, password_hash, role, enabled, created_at, doctor_id)
VALUES ('test_doc', '$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0',
        'DOCTOR', 1, NOW(6), NULL);

-- باید خطا بدهد (نقش غیرپزشک با doctor_id)
INSERT INTO users (username, password_hash, role, enabled, created_at, doctor_id)
VALUES ('test_rec', '$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0',
        'RECEPTIONIST', 1, NOW(6), 5);