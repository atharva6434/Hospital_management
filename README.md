# Hospital Management System (Java & SQL)

A layered **Hospital Management System** built with **Java 17**, **JDBC**, **MySQL 8.0**, and both a **Java Swing Desktop GUI** and an **Interactive Console CLI**.

## Features

- **Database Schema & Views (`sql/schema.sql`, `sql/seed.sql`)**
  - Normalized MySQL 8.0 tables: `departments`, `doctors`, `patients`, `rooms`, `appointments`, `admissions`, `prescriptions`, `prescription_items`, `bills`, `bill_items`.
  - Foreign keys, check constraints, indexes, and reporting views (`v_active_admissions`, `v_patient_billing_summary`, `v_doctor_appointment_counts`).
- **Patient & Doctor Management**
  - Register, search, edit, and delete patients with blood-group, phone, email, and emergency contact validation.
  - Manage hospital departments, doctors, specializations, consultation fees, and availability status.
- **Appointment Scheduling**
  - Prevents double-booking a doctor within a 30-minute window.
  - Complete appointments with automatic consultation bill generation, or cancel with notes.
- **In-Patient Admissions & Room Tracking**
  - Atomic JDBC transactions: admitting a patient marks the room `OCCUPIED`; discharging computes stay duration (`days * daily_rate` + extra charges), generates an itemized final bill, and releases the room back to `AVAILABLE`.
- **Prescriptions & Billing**
  - Multi-item prescriptions linked to patients and doctors.
  - Itemized bills with `UNPAID`, `PARTIAL`, and `PAID` payment tracking (`SELECT ... FOR UPDATE`).
- **Dual Interfaces**
  - **Swing GUI** (default) with Dashboard metrics, tabbed workspaces, search, and dialogs.
  - **Console CLI** (`--cli`) for terminal operation.

## Project Structure

- `sql/schema.sql` — MySQL schema, constraints, indexes, and views
- `sql/seed.sql` — Sample hospital dataset
- `config/db.properties` — JDBC URL, username, password, driver config (overridable via `HMS_DB_URL`, `HMS_DB_USER`, `HMS_DB_PASSWORD`)
- `src/main/java/com/hospital/model/` — Domain entities and enums
- `src/main/java/com/hospital/dao/` — DAO interfaces & `jdbc/` implementations
- `src/main/java/com/hospital/service/` — Validation, business rules, and `HospitalContext`
- `src/main/java/com/hospital/ui/` — Swing GUI (`swing/`), CLI (`cli/`), and `Main`
- `src/test/java/com/hospital/` — JUnit 4 unit & script tests
- `scripts/` — PowerShell `build.ps1`, `test.ps1`, and `run.ps1`

## Setup & Running

1. **Configure MySQL credentials** in `config/db.properties` (or set `HMS_DB_URL`, `HMS_DB_USER`, `HMS_DB_PASSWORD`).
2. **Initialize the database & sample data** (either via MySQL client or the Java CLI):
   ```cmd
   scripts\run.cmd --seed-db
   ```
   Or manually in MySQL:
   ```sql
   SOURCE sql/schema.sql;
   SOURCE sql/seed.sql;
   ```
3. **Launch the Swing GUI**:
   ```cmd
   scripts\run.cmd
   ```
4. **Launch the Interactive CLI**:
   ```cmd
   scripts\run.cmd --cli
   ```
5. **Run Unit Tests**:
   ```cmd
   scripts\test.cmd
   ```
