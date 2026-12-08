-- V3: Basic & Compulsory Student Details (DOB, Gender, Contact, Address, Emergency Contact)

ALTER TABLE students
    ADD COLUMN IF NOT EXISTS date_of_birth     DATE,
    ADD COLUMN IF NOT EXISTS gender            VARCHAR(20),
    ADD COLUMN IF NOT EXISTS student_phone     VARCHAR(20),
    ADD COLUMN IF NOT EXISTS student_email     VARCHAR(150),
    ADD COLUMN IF NOT EXISTS address           TEXT,
    ADD COLUMN IF NOT EXISTS emergency_contact VARCHAR(150);
