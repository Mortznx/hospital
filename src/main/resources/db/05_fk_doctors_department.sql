USE hospital_db;

ALTER TABLE doctors
  ADD CONSTRAINT fk_doctors_department
  FOREIGN KEY (department_id) REFERENCES departments (id);