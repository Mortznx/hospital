USE hospital_db;

-- ۱) بیمار جدید
INSERT INTO patients (patient_code, first_name, last_name, national_id, phone_number,
                      birth_date, gender, blood_type, registration_date, active)
VALUES ('T-P1', 'Test', 'Patient', '9100000001', '09120000000',
        '1990-05-01', 'MALE', 'O+', NOW(6), 1);
SET @patient = LAST_INSERT_ID();

-- ۲ و ۳) پزشک جدید و اختصاص به دپارتمان
SET @dept = (SELECT id FROM departments WHERE name = 'Cardiology');
INSERT INTO doctors (medical_code, first_name, last_name, national_id,
                     specialization, visit_fee, active, department_id)
VALUES ('T-D1', 'Test', 'Doctor', '9000000001', 'Cardiology', 500000.00, 1, @dept);
SET @doctor = LAST_INSERT_ID();

-- ۴) برنامه‌ی کاری: شنبه‌ها ۸ تا ۱۲
INSERT INTO doctor_schedules (doctor_id, day_of_week, start_time, end_time,
                              valid_from, valid_until, active)
VALUES (@doctor, 'SATURDAY', '08:00:00', '12:00:00', '2026-12-01', NULL, 1);

-- ۵) نوبت (۱۲ آذر ۱۴۰۵ = شنبه ۵ دسامبر ۲۰۲۶)
INSERT INTO appointments (patient_id, doctor_id, appointment_date_time, end_date_time,
                          status, reason, created_at)
VALUES (@patient, @doctor, '2026-12-05 09:00:00', '2026-12-05 09:15:00',
        'CONFIRMED', 'T-test', NOW(6));
SET @appt = LAST_INSERT_ID();

-- ۶) پرونده‌ی پزشکی و تکمیل نوبت
INSERT INTO medical_records (patient_id, doctor_id, appointment_id, visit_date,
                             symptoms, diagnosis)
VALUES (@patient, @doctor, @appt, '2026-12-05 09:05:00', 'Chest pain', 'Mild angina');
SET @record = LAST_INSERT_ID();
UPDATE appointments SET status = 'COMPLETED' WHERE id = @appt;

-- ۷) نسخه و دو دارو
INSERT INTO prescriptions (medical_record_id, prescription_date, notes, finalized)
VALUES (@record, NOW(6), 'T-test', 0);
SET @presc = LAST_INSERT_ID();
INSERT INTO prescription_items (prescription_id, medicine_id, dosage, frequency,
                                duration, quantity, instructions)
VALUES
 (@presc, (SELECT id FROM medicines WHERE name = 'Acetaminophen 500mg'),
  '500mg', 'Every 8 hours', '5 days', 15, 'After meals'),
 (@presc, (SELECT id FROM medicines WHERE name = 'Omeprazole 20mg'),
  '20mg', 'Once daily', '10 days', 10, 'Before breakfast');

-- ۸) بستری و اختصاص تخت
SET @bed = (SELECT b.id FROM beds b JOIN rooms r ON r.id = b.room_id
            WHERE r.room_number = 'G-201' AND b.bed_number = '1');
INSERT INTO admissions (patient_id, bed_id, admission_date, admission_reason, status)
VALUES (@patient, @bed, '2026-12-05 10:00:00', 'T-test', 'ADMITTED');
SET @adm = LAST_INSERT_ID();
UPDATE beds SET status = 'OCCUPIED', version = version + 1 WHERE id = @bed;

-- ۹) ترخیص
UPDATE admissions SET status = 'DISCHARGED', discharge_date = '2026-12-08 10:00:00'
WHERE id = @adm;
UPDATE beds SET status = 'AVAILABLE', version = version + 1 WHERE id = @bed;

-- ۱۰) صورتحساب، اقلام و دو پرداخت
INSERT INTO invoices (patient_id, issue_date, status)
VALUES (@patient, NOW(6), 'ISSUED');
SET @inv = LAST_INSERT_ID();
INSERT INTO invoice_items (invoice_id, description, quantity, unit_price)
VALUES (@inv, 'Visit fee', 1, 500000.00),
       (@inv, 'Bed per night', 3, 1200000.00);
INSERT INTO payments (invoice_id, amount, payment_date, payment_method, transaction_reference)
VALUES (@inv, 1000000.00, NOW(6), 'CASH', NULL),
       (@inv, 1500000.00, NOW(6), 'CARD', 'T-REF-1');
UPDATE invoices SET status = 'PARTIALLY_PAID' WHERE id = @inv;

-- نتیجه: جمع، پرداخت‌شده، باقی‌مانده
SELECT t.total, p.paid, t.total - p.paid AS remaining
FROM (SELECT SUM(quantity * unit_price) AS total FROM invoice_items WHERE invoice_id = @inv) t,
     (SELECT SUM(amount) AS paid FROM payments WHERE invoice_id = @inv) p;