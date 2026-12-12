-- Sample Seed Data for Hospital Management System
USE hospital_mgmt;

INSERT INTO departments (name, description, floor_number, phone_ext) VALUES
('General Medicine', 'Primary care, internal medicine, and diagnostics', 1, '101'),
('Cardiology', 'Heart and vascular care unit', 2, '201'),
('Orthopedics', 'Bone, joint, and trauma surgery', 3, '301'),
('Pediatrics', 'Infant, child, and adolescent healthcare', 2, '205'),
('Neurology', 'Brain, spine, and nervous system care', 4, '401');

INSERT INTO doctors (first_name, last_name, specialization, department_id, license_number, phone, email, consultation_fee, available) VALUES
('Ananya', 'Sharma', 'Internal Medicine', 1, 'MED-2019-1042', '+91-98201-11001', 'ananya.sharma@hospital.org', 600.00, TRUE),
('Vikram', 'Mehta', 'Interventional Cardiologist', 2, 'MED-2015-0891', '+91-98201-11002', 'vikram.mehta@hospital.org', 1200.00, TRUE),
('Priya', 'Nair', 'Orthopedic Surgeon', 3, 'MED-2017-0456', '+91-98201-11003', 'priya.nair@hospital.org', 1000.00, TRUE),
('Rohan', 'Kulkarni', 'Pediatrician', 4, 'MED-2020-1210', '+91-98201-11004', 'rohan.kulkarni@hospital.org', 700.00, TRUE),
('Meera', 'Desai', 'Neurologist', 5, 'MED-2016-0673', '+91-98201-11005', 'meera.desai@hospital.org', 1300.00, TRUE);

INSERT INTO patients (first_name, last_name, date_of_birth, gender, blood_group, phone, email, address, emergency_contact_name, emergency_contact_phone) VALUES
('Aarav', 'Patel', '1992-05-14', 'MALE', 'O+', '+91-98111-22001', 'aarav.patel@example.com', '14 MG Road, Pune', 'Neha Patel', '+91-98111-22099'),
('Sneha', 'Iyer', '1986-11-23', 'FEMALE', 'A+', '+91-98111-22002', 'sneha.iyer@example.com', '82 Indiranagar, Bengaluru', 'Karthik Iyer', '+91-98111-22098'),
('Kabir', 'Verma', '2016-03-08', 'MALE', 'B+', '+91-98111-22003', 'verma.family@example.com', '5 Civil Lines, Jaipur', 'Pooja Verma', '+91-98111-22097'),
('Diya', 'Rao', '1974-09-30', 'FEMALE', 'AB+', '+91-98111-22004', 'diya.rao@example.com', '29 Banjara Hills, Hyderabad', 'Suresh Rao', '+91-98111-22096');

INSERT INTO rooms (room_number, department_id, room_type, daily_rate, status) VALUES
('101-A', 1, 'GENERAL', 1500.00, 'AVAILABLE'),
('102-A', 1, 'SEMI_PRIVATE', 2800.00, 'AVAILABLE'),
('201-C', 2, 'ICU', 6500.00, 'OCCUPIED'),
('202-C', 2, 'PRIVATE', 4500.00, 'AVAILABLE'),
('301-O', 3, 'PRIVATE', 4200.00, 'AVAILABLE'),
('401-N', 5, 'ICU', 7000.00, 'MAINTENANCE');

INSERT INTO appointments (patient_id, doctor_id, appointment_time, status, reason, notes) VALUES
(1, 1, '2026-12-13 10:00:00', 'SCHEDULED', 'Persistent fever and fatigue', 'CBC and malaria panel advised'),
(2, 2, '2026-12-13 11:30:00', 'COMPLETED', 'Routine ECG and blood pressure check', 'Vitals stable, continue medication'),
(3, 4, '2026-12-14 09:30:00', 'SCHEDULED', 'Seasonal cough and vaccination review', 'Check immunization chart');

INSERT INTO admissions (patient_id, room_id, attending_doctor_id, admitted_at, discharged_at, diagnosis, status, notes) VALUES
(4, 3, 2, '2026-12-10 14:20:00', NULL, 'Acute atrial fibrillation observation', 'ADMITTED', 'Continuous telemetry monitoring');

INSERT INTO prescriptions (patient_id, doctor_id, appointment_id, prescribed_at, diagnosis, instructions) VALUES
(2, 2, 2, '2026-12-13 11:55:00', 'Stage 1 Hypertension', 'Low-sodium diet, daily 30-min walk, follow up in 4 weeks.');

INSERT INTO prescription_items (prescription_id, medication_name, dosage, frequency, duration_days) VALUES
(1, 'Amlodipine', '5 mg', 'Once daily after breakfast', 30),
(1, 'Atorvastatin', '10 mg', 'Once daily at bedtime', 30);

INSERT INTO bills (patient_id, appointment_id, admission_id, total_amount, paid_amount, payment_status, issued_at, paid_at) VALUES
(2, 2, NULL, 1650.00, 1650.00, 'PAID', '2026-12-13 12:05:00', '2026-12-13 12:10:00'),
(4, NULL, 1, 13000.00, 5000.00, 'PARTIAL', '2026-12-12 09:00:00', NULL);

INSERT INTO bill_items (bill_id, description, quantity, unit_price, line_total) VALUES
(1, 'Cardiology Consultation - Dr. Vikram Mehta', 1, 1200.00, 1200.00),
(1, '12-Lead ECG Screening', 1, 450.00, 450.00),
(2, 'ICU Bed Charges (2 Days)', 2, 6500.00, 13000.00);
