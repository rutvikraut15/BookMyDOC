-- BookMyDOC Initial Schema and Seed Data

CREATE TABLE doctors (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    specialty VARCHAR(100) NOT NULL,
    consultation_fee NUMERIC(10, 2) NOT NULL CHECK (consultation_fee > 0),
    experience_in_years INTEGER NOT NULL CHECK (experience_in_years >= 0)
);

CREATE TABLE patients (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE appointments (
    id BIGSERIAL PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    appointment_time TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('BOOKED', 'CANCELLED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients (id)
);

-- Indexes for frequently queried columns
CREATE INDEX idx_doctors_specialty ON doctors (LOWER(specialty));
CREATE INDEX idx_appointments_patient_id ON appointments (patient_id);
CREATE INDEX idx_appointments_doctor_time ON appointments (doctor_id, appointment_time);

-- Partial unique index to guarantee a doctor can never have two active (BOOKED)
-- appointments at the exact same date and time, even under concurrent requests.
-- Cancelled appointments are excluded so the slot becomes available for rebooking.
CREATE UNIQUE INDEX unique_active_doctor_appointment
ON appointments (doctor_id, appointment_time)
WHERE status = 'BOOKED';

-- Seed data: Doctors (6 records)
INSERT INTO doctors (name, specialty, consultation_fee, experience_in_years) VALUES
    ('Dr. Ananya Sharma', 'Cardiology', 1200.00, 12),
    ('Dr. Rajesh Kulkarni', 'Dermatology', 800.00, 8),
    ('Dr. Meera Nair', 'Pediatrics', 700.00, 10),
    ('Dr. Vikram Deshmukh', 'Orthopedics', 1000.00, 15),
    ('Dr. Priya Joshi', 'Neurology', 1500.00, 11),
    ('Dr. Arjun Mehta', 'Cardiology', 1100.00, 7);

-- Seed data: Patients (4 records)
INSERT INTO patients (name, phone, email) VALUES
    ('Rohan Patil', '9876543210', 'rohan.patil@example.com'),
    ('Sneha Verma', '9876501234', 'sneha.verma@example.com'),
    ('Amitabh Rao', '9822011223', 'amitabh.rao@example.com'),
    ('Kavita Singh', '9811223344', 'kavita.singh@example.com');
