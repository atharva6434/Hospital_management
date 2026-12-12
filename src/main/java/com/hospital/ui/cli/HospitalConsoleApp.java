package com.hospital.ui.cli;

import com.hospital.model.*;
import com.hospital.service.HospitalContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive text-based Hospital Management System CLI.
 */
public class HospitalConsoleApp {
    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HospitalContext context;
    private final Scanner scanner = new Scanner(System.in);

    public HospitalConsoleApp(HospitalContext context) {
        this.context = context;
    }

    public void run() {
        System.out.println("=== CityCare Hospital Management System (CLI) ===");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Select option");
            try {
                switch (choice) {
                    case "1" -> showDashboard();
                    case "2" -> listPatients();
                    case "3" -> registerPatient();
                    case "4" -> listDoctors();
                    case "5" -> bookAppointment();
                    case "6" -> listAppointments();
                    case "7" -> admitPatient();
                    case "8" -> dischargePatient();
                    case "9" -> listBills();
                    case "10" -> payBill();
                    case "11" -> writePrescription();
                    case "12" -> initDatabase();
                    case "0" -> running = false;
                    default -> System.out.println("Unknown option. Please try again.");
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }

    private void printMenu() {
        System.out.println("\n--- Main Menu ---");
        System.out.println("1.  Dashboard Summary");
        System.out.println("2.  List / Search Patients");
        System.out.println("3.  Register New Patient");
        System.out.println("4.  List Doctors");
        System.out.println("5.  Book Appointment");
        System.out.println("6.  List Appointments");
        System.out.println("7.  Admit Patient to Room");
        System.out.println("8.  Discharge Patient & Generate Bill");
        System.out.println("9.  List Bills");
        System.out.println("10. Record Bill Payment");
        System.out.println("11. Write Prescription");
        System.out.println("12. Initialize Database (schema + seed)");
        System.out.println("0.  Exit");
    }

    private void showDashboard() {
        DashboardSummary s = context.getDashboardSummary();
        System.out.println("\n--- Hospital Summary ---");
        System.out.println("Patients:               " + s.getTotalPatients());
        System.out.println("Doctors:                " + s.getTotalDoctors());
        System.out.println("Scheduled Appointments: " + s.getScheduledAppointments());
        System.out.println("Active Admissions:      " + s.getActiveAdmissions());
        System.out.println("Available Rooms:        " + s.getAvailableRooms());
        System.out.println("Collected Revenue:      " + s.getCollectedRevenue());
        System.out.println("Outstanding Balance:    " + s.getOutstandingRevenue());
    }

    private void listPatients() {
        String query = prompt("Search term (blank for all)");
        List<Patient> patients = context.getPatientService().searchPatients(query);
        System.out.println("\nID | Name | DOB | Gender | Blood | Phone");
        for (Patient p : patients) {
            System.out.printf("%d | %s | %s | %s | %s | %s%n",
                    p.getPatientId(), p.getFullName(), p.getDateOfBirth(),
                    p.getGender(), p.getBloodGroup(), p.getPhone());
        }
    }

    private void registerPatient() {
        Patient p = new Patient();
        p.setFirstName(prompt("First name"));
        p.setLastName(prompt("Last name"));
        p.setDateOfBirth(LocalDate.parse(prompt("Date of birth (YYYY-MM-DD)")));
        p.setGender(Gender.valueOf(prompt("Gender (MALE/FEMALE/OTHER)").toUpperCase()));
        p.setBloodGroup(prompt("Blood group (e.g., O+)"));
        p.setPhone(prompt("Phone"));
        p.setEmail(prompt("Email (optional)"));
        p.setAddress(prompt("Address (optional)"));
        Patient saved = context.getPatientService().registerPatient(p);
        System.out.println("Registered patient #" + saved.getPatientId() + ": " + saved.getFullName());
    }

    private void listDoctors() {
        List<Doctor> doctors = context.getDoctorService().listDoctors();
        System.out.println("\nID | Name | Specialization | Department | Fee | Available");
        for (Doctor d : doctors) {
            System.out.printf("%d | %s | %s | %s | %s | %s%n",
                    d.getDoctorId(), d.getFullName(), d.getSpecialization(),
                    d.getDepartmentName(), d.getConsultationFee(), d.isAvailable());
        }
    }

    private void bookAppointment() {
        int patientId = Integer.parseInt(prompt("Patient ID"));
        int doctorId = Integer.parseInt(prompt("Doctor ID"));
        LocalDateTime time = LocalDateTime.parse(prompt("Date/Time (YYYY-MM-DD HH:MM)"), DT_FORMAT);
        String reason = prompt("Reason");
        String notes = prompt("Notes (optional)");
        Appointment appt = context.getAppointmentService().bookAppointment(patientId, doctorId, time, reason, notes);
        System.out.println("Appointment booked: #" + appt.getAppointmentId());
    }

    private void listAppointments() {
        List<Appointment> appts = context.getAppointmentService().listAppointments();
        System.out.println("\nID | Patient | Doctor | Time | Status | Reason");
        for (Appointment a : appts) {
            System.out.printf("%d | %s | %s | %s | %s | %s%n",
                    a.getAppointmentId(), a.getPatientName(), a.getDoctorName(),
                    a.getAppointmentTime().format(DT_FORMAT), a.getStatus(), a.getReason());
        }
    }

    private void admitPatient() {
        System.out.println("Available rooms:");
        for (Room r : context.getDepartmentService().listAvailableRooms()) {
            System.out.printf("  Room #%d: %s (%s, %s/day)%n",
                    r.getRoomId(), r.getRoomNumber(), r.getRoomType(), r.getDailyRate());
        }
        int patientId = Integer.parseInt(prompt("Patient ID"));
        int roomId = Integer.parseInt(prompt("Room ID"));
        int doctorId = Integer.parseInt(prompt("Attending Doctor ID"));
        String diagnosis = prompt("Diagnosis");
        String notes = prompt("Notes (optional)");
        Admission adm = context.getAdmissionService().admitPatient(patientId, roomId, doctorId, diagnosis, notes);
        System.out.println("Patient admitted. Admission #" + adm.getAdmissionId());
    }

    private void dischargePatient() {
        System.out.println("Active admissions:");
        for (Admission a : context.getAdmissionService().listActiveAdmissions()) {
            System.out.printf("  Admission #%d: %s in Room %s (admitted %s)%n",
                    a.getAdmissionId(), a.getPatientName(), a.getRoomNumber(), a.getAdmittedAt().format(DT_FORMAT));
        }
        int admissionId = Integer.parseInt(prompt("Admission ID to discharge"));
        BigDecimal extra = new BigDecimal(prompt("Additional lab/procedure charges (0 if none)"));
        String desc = extra.compareTo(BigDecimal.ZERO) > 0 ? prompt("Additional charges description") : "";
        String notes = prompt("Discharge notes");
        Bill bill = context.getAdmissionService().dischargePatient(admissionId, LocalDateTime.now(), extra, desc, notes);
        System.out.println("Discharged! Final Bill #" + bill.getBillId() + " Total: " + bill.getTotalAmount());
    }

    private void listBills() {
        for (Bill b : context.getBillingService().listBills()) {
            System.out.printf("Bill #%d | %s | Total: %s | Paid: %s | Due: %s | %s%n",
                    b.getBillId(), b.getPatientName(), b.getTotalAmount(),
                    b.getPaidAmount(), b.getBalanceDue(), b.getPaymentStatus());
        }
    }

    private void payBill() {
        int billId = Integer.parseInt(prompt("Bill ID"));
        BigDecimal amount = new BigDecimal(prompt("Payment amount"));
        Bill updated = context.getBillingService().recordPayment(billId, amount);
        System.out.println("Payment recorded. Status: " + updated.getPaymentStatus()
                + ", Remaining due: " + updated.getBalanceDue());
    }

    private void writePrescription() {
        Prescription pr = new Prescription();
        pr.setPatientId(Integer.parseInt(prompt("Patient ID")));
        pr.setDoctorId(Integer.parseInt(prompt("Doctor ID")));
        pr.setDiagnosis(prompt("Diagnosis"));
        pr.setInstructions(prompt("Instructions"));
        String med = prompt("Medication name");
        String dosage = prompt("Dosage (e.g., 500 mg)");
        String freq = prompt("Frequency (e.g., Twice daily)");
        int days = Integer.parseInt(prompt("Duration (days)"));
        pr.setItems(List.of(new PrescriptionItem(med, dosage, freq, days)));
        Prescription saved = context.getPrescriptionService().createPrescription(pr);
        System.out.println("Prescription #" + saved.getPrescriptionId() + " created.");
    }

    private void initDatabase() {
        String ans = prompt("Load sample seed data as well? (yes/no)");
        boolean seed = ans.equalsIgnoreCase("yes") || ans.equalsIgnoreCase("y");
        context.initializeSchemaAndSeed(seed);
        System.out.println("Database initialized successfully.");
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }
}
