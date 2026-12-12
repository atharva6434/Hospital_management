package com.hospital;

import com.hospital.dao.*;
import com.hospital.exception.ValidationException;
import com.hospital.model.*;
import com.hospital.service.*;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class HospitalServicesTest {

    private DepartmentService departmentService;
    private PatientService patientService;
    private DoctorService doctorService;
    private AppointmentService appointmentService;
    private AdmissionService admissionService;
    private BillingService billingService;
    private PrescriptionService prescriptionService;

    private Department cardiology;
    private Doctor doctor;
    private Patient patient;
    private Room icuRoom;

    @Before
    public void setUp() {
        InMemoryContext mem = new InMemoryContext();
        departmentService = new DepartmentService(mem.departmentDao, mem.roomDao);
        patientService = new PatientService(mem.patientDao);
        doctorService = new DoctorService(mem.doctorDao, mem.departmentDao);
        appointmentService = new AppointmentService(mem.appointmentDao, mem.patientDao, mem.doctorDao, mem.billDao);
        admissionService = new AdmissionService(mem.admissionDao, mem.patientDao, mem.doctorDao, mem.roomDao);
        billingService = new BillingService(mem.billDao, mem.patientDao);
        prescriptionService = new PrescriptionService(mem.prescriptionDao, mem.patientDao, mem.doctorDao);

        cardiology = departmentService.createDepartment(new Department(0, "Cardiology", "Heart care", 2, "201"));

        Doctor d = new Doctor();
        d.setFirstName("Vikram");
        d.setLastName("Mehta");
        d.setSpecialization("Cardiologist");
        d.setDepartmentId(cardiology.getDepartmentId());
        d.setLicenseNumber("MED-1001");
        d.setPhone("+91-98201-11002");
        d.setEmail("vikram@hospital.org");
        d.setConsultationFee(new BigDecimal("1200.00"));
        d.setAvailable(true);
        doctor = doctorService.registerDoctor(d);

        Patient p = new Patient();
        p.setFirstName("Aarav");
        p.setLastName("Patel");
        p.setDateOfBirth(LocalDate.of(1992, 5, 14));
        p.setGender(Gender.MALE);
        p.setBloodGroup("o+");
        p.setPhone("+91-98111-22001");
        patient = patientService.registerPatient(p);

        Room r = new Room();
        r.setRoomNumber("201-C");
        r.setDepartmentId(cardiology.getDepartmentId());
        r.setRoomType(RoomType.ICU);
        r.setDailyRate(new BigDecimal("5000.00"));
        r.setStatus(RoomStatus.AVAILABLE);
        icuRoom = departmentService.createRoom(r);
    }

    @Test
    public void booksCompletesAndBillsAppointmentWithoutDoubleBooking() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 20, 10, 0);
        Appointment appt = appointmentService.bookAppointment(
                patient.getPatientId(), doctor.getDoctorId(), slot, "Chest checkup", "");
        assertEquals(AppointmentStatus.SCHEDULED, appt.getStatus());

        try {
            appointmentService.bookAppointment(
                    patient.getPatientId(), doctor.getDoctorId(), slot.plusMinutes(15), "Followup", "");
            fail("Expected overlapping booking to fail");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("already has a scheduled appointment"));
        }

        Bill bill = appointmentService.completeAppointment(appt.getAppointmentId(), "Routine ECG done", true);
        assertNotNull(bill);
        assertEquals(0, new BigDecimal("1200.00").compareTo(bill.getTotalAmount()));
        assertEquals(PaymentStatus.UNPAID, bill.getPaymentStatus());
    }

    @Test
    public void admitsAndDischargesPatientWithRoomLifecycleAndPartialPayments() {
        Admission adm = admissionService.admitPatient(
                patient.getPatientId(), icuRoom.getRoomId(), doctor.getDoctorId(), "Arrhythmia", "Telemetry");
        assertEquals(AdmissionStatus.ADMITTED, adm.getStatus());
        assertEquals(RoomStatus.OCCUPIED, departmentService.listRooms().get(0).getStatus());

        try {
            admissionService.admitPatient(
                    patient.getPatientId(), icuRoom.getRoomId(), doctor.getDoctorId(), "Duplicate", "");
            fail("Expected duplicate active admission to fail");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("already has an active admission"));
        }

        LocalDateTime dischargeTime = adm.getAdmittedAt().plusHours(30); // rounds up to 2 days -> 10000
        Bill bill = admissionService.dischargePatient(
                adm.getAdmissionId(), dischargeTime, new BigDecimal("1500.00"), "Blood Panel", "Stable");

        assertEquals(RoomStatus.AVAILABLE, departmentService.listRooms().get(0).getStatus());
        assertEquals(0, new BigDecimal("11500.00").compareTo(bill.getTotalAmount()));
        assertEquals(2, bill.getItems().size());

        Bill partial = billingService.recordPayment(bill.getBillId(), new BigDecimal("4000.00"));
        assertEquals(PaymentStatus.PARTIAL, partial.getPaymentStatus());
        assertEquals(0, new BigDecimal("7500.00").compareTo(partial.getBalanceDue()));

        Bill paid = billingService.recordPayment(bill.getBillId(), new BigDecimal("7500.00"));
        assertEquals(PaymentStatus.PAID, paid.getPaymentStatus());
        assertEquals(0, BigDecimal.ZERO.compareTo(paid.getBalanceDue()));
    }

    @Test(expected = ValidationException.class)
    public void rejectsPrescriptionWithoutItems() {
        Prescription pr = new Prescription();
        pr.setPatientId(patient.getPatientId());
        pr.setDoctorId(doctor.getDoctorId());
        pr.setDiagnosis("Hypertension");
        prescriptionService.createPrescription(pr);
    }

    @Test
    public void createsPrescriptionWithMedications() {
        Prescription pr = new Prescription();
        pr.setPatientId(patient.getPatientId());
        pr.setDoctorId(doctor.getDoctorId());
        pr.setDiagnosis("Mild Infection");
        pr.setItems(List.of(new PrescriptionItem("Amoxicillin", "500 mg", "3x daily", 5)));
        Prescription saved = prescriptionService.createPrescription(pr);
        assertTrue(saved.getPrescriptionId() > 0);
        assertEquals(1, prescriptionService.listByPatient(patient.getPatientId()).size());
    }

    /**
     * In-memory DAO collaborators for fast isolated unit testing of service rules.
     */
    private static class InMemoryContext {
        final AtomicInteger seq = new AtomicInteger(1);
        final Map<Integer, Department> departments = new LinkedHashMap<>();
        final Map<Integer, Doctor> doctors = new LinkedHashMap<>();
        final Map<Integer, Patient> patients = new LinkedHashMap<>();
        final Map<Integer, Room> rooms = new LinkedHashMap<>();
        final Map<Integer, Appointment> appointments = new LinkedHashMap<>();
        final Map<Integer, Admission> admissions = new LinkedHashMap<>();
        final Map<Integer, Prescription> prescriptions = new LinkedHashMap<>();
        final Map<Integer, Bill> bills = new LinkedHashMap<>();

        final DepartmentDao departmentDao = new DepartmentDao() {
            @Override public Department create(Department d) { d.setDepartmentId(seq.getAndIncrement()); departments.put(d.getDepartmentId(), d); return d; }
            @Override public Optional<Department> findById(int id) { return Optional.ofNullable(departments.get(id)); }
            @Override public List<Department> findAll() { return new ArrayList<>(departments.values()); }
            @Override public boolean update(Department d) { departments.put(d.getDepartmentId(), d); return true; }
            @Override public boolean delete(int id) { return departments.remove(id) != null; }
        };

        final DoctorDao doctorDao = new DoctorDao() {
            @Override public Doctor create(Doctor d) { d.setDoctorId(seq.getAndIncrement()); doctors.put(d.getDoctorId(), d); return d; }
            @Override public Optional<Doctor> findById(int id) { return Optional.ofNullable(doctors.get(id)); }
            @Override public List<Doctor> findAll() { return new ArrayList<>(doctors.values()); }
            @Override public List<Doctor> findByDepartment(int deptId) { return doctors.values().stream().filter(d -> d.getDepartmentId() == deptId).toList(); }
            @Override public List<Doctor> search(String q) { return findAll(); }
            @Override public boolean update(Doctor d) { doctors.put(d.getDoctorId(), d); return true; }
            @Override public boolean delete(int id) { return doctors.remove(id) != null; }
        };

        final PatientDao patientDao = new PatientDao() {
            @Override public Patient create(Patient p) { p.setPatientId(seq.getAndIncrement()); patients.put(p.getPatientId(), p); return p; }
            @Override public Optional<Patient> findById(int id) { return Optional.ofNullable(patients.get(id)); }
            @Override public List<Patient> findAll() { return new ArrayList<>(patients.values()); }
            @Override public List<Patient> search(String q) { return findAll(); }
            @Override public boolean update(Patient p) { patients.put(p.getPatientId(), p); return true; }
            @Override public boolean delete(int id) { return patients.remove(id) != null; }
        };

        final RoomDao roomDao = new RoomDao() {
            @Override public Room create(Room r) { r.setRoomId(seq.getAndIncrement()); rooms.put(r.getRoomId(), r); return r; }
            @Override public Optional<Room> findById(int id) { return Optional.ofNullable(rooms.get(id)); }
            @Override public List<Room> findAll() { return new ArrayList<>(rooms.values()); }
            @Override public List<Room> findByStatus(RoomStatus s) { return rooms.values().stream().filter(r -> r.getStatus() == s).toList(); }
            @Override public boolean updateStatus(int roomId, RoomStatus s) { rooms.get(roomId).setStatus(s); return true; }
            @Override public boolean update(Room r) { rooms.put(r.getRoomId(), r); return true; }
        };

        final AppointmentDao appointmentDao = new AppointmentDao() {
            @Override public Appointment create(Appointment a) { a.setAppointmentId(seq.getAndIncrement()); appointments.put(a.getAppointmentId(), a); return a; }
            @Override public Optional<Appointment> findById(int id) { return Optional.ofNullable(appointments.get(id)); }
            @Override public List<Appointment> findAll() { return new ArrayList<>(appointments.values()); }
            @Override public List<Appointment> findByPatient(int pid) { return appointments.values().stream().filter(a -> a.getPatientId() == pid).toList(); }
            @Override public List<Appointment> findByDoctor(int did) { return appointments.values().stream().filter(a -> a.getDoctorId() == did).toList(); }
            @Override public boolean existsConflict(int did, LocalDateTime start, LocalDateTime end) {
                return appointments.values().stream().anyMatch(a ->
                        a.getDoctorId() == did && a.getStatus() == AppointmentStatus.SCHEDULED
                                && !a.getAppointmentTime().isBefore(start) && !a.getAppointmentTime().isAfter(end));
            }
            @Override public boolean updateStatus(int id, AppointmentStatus s, String notes) {
                Appointment a = appointments.get(id); if (a == null) return false; a.setStatus(s); a.setNotes(notes); return true;
            }
            @Override public boolean delete(int id) { return appointments.remove(id) != null; }
        };

        final BillDao billDao = new BillDao() {
            @Override public Bill create(Bill b) { b.setBillId(seq.getAndIncrement()); bills.put(b.getBillId(), b); return b; }
            @Override public Optional<Bill> findById(int id) { return Optional.ofNullable(bills.get(id)); }
            @Override public List<Bill> findAll() { return new ArrayList<>(bills.values()); }
            @Override public List<Bill> findByPatient(int pid) { return bills.values().stream().filter(b -> b.getPatientId() == pid).toList(); }
            @Override public Bill recordPayment(int id, BigDecimal amount, LocalDateTime paidAt) {
                Bill b = bills.get(id);
                BigDecimal newPaid = b.getPaidAmount().add(amount);
                if (newPaid.compareTo(b.getTotalAmount()) > 0) throw new ValidationException("Overpayment");
                b.setPaidAmount(newPaid);
                b.setPaymentStatus(newPaid.compareTo(b.getTotalAmount()) == 0 ? PaymentStatus.PAID : PaymentStatus.PARTIAL);
                if (b.getPaymentStatus() == PaymentStatus.PAID) b.setPaidAt(paidAt);
                return b;
            }
        };

        final AdmissionDao admissionDao = new AdmissionDao() {
            @Override public Admission admitPatient(Admission adm) {
                adm.setAdmissionId(seq.getAndIncrement());
                admissions.put(adm.getAdmissionId(), adm);
                rooms.get(adm.getRoomId()).setStatus(RoomStatus.OCCUPIED);
                return adm;
            }
            @Override public Optional<Admission> findById(int id) { return Optional.ofNullable(admissions.get(id)); }
            @Override public Optional<Admission> findActiveByPatient(int pid) {
                return admissions.values().stream().filter(a -> a.getPatientId() == pid && a.getStatus() == AdmissionStatus.ADMITTED).findFirst();
            }
            @Override public List<Admission> findAll() { return new ArrayList<>(admissions.values()); }
            @Override public List<Admission> findActive() { return admissions.values().stream().filter(a -> a.getStatus() == AdmissionStatus.ADMITTED).toList(); }
            @Override public Bill dischargePatient(int id, LocalDateTime dischargedAt, String notes, Bill finalBill) {
                Admission a = admissions.get(id);
                a.setStatus(AdmissionStatus.DISCHARGED);
                a.setDischargedAt(dischargedAt);
                a.setNotes(notes);
                rooms.get(a.getRoomId()).setStatus(RoomStatus.AVAILABLE);
                return billDao.create(finalBill);
            }
        };

        final PrescriptionDao prescriptionDao = new PrescriptionDao() {
            @Override public Prescription create(Prescription pr) { pr.setPrescriptionId(seq.getAndIncrement()); prescriptions.put(pr.getPrescriptionId(), pr); return pr; }
            @Override public Optional<Prescription> findById(int id) { return Optional.ofNullable(prescriptions.get(id)); }
            @Override public List<Prescription> findAll() { return new ArrayList<>(prescriptions.values()); }
            @Override public List<Prescription> findByPatient(int pid) { return prescriptions.values().stream().filter(p -> p.getPatientId() == pid).toList(); }
        };
    }
}
