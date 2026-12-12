package com.hospital.service;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.PatientDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.*;
import com.hospital.util.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AppointmentService {
    private static final int SLOT_BUFFER_MINUTES = 29;

    private final AppointmentDao appointmentDao;
    private final PatientDao patientDao;
    private final DoctorDao doctorDao;
    private final BillDao billDao;

    public AppointmentService(AppointmentDao appointmentDao, PatientDao patientDao,
                              DoctorDao doctorDao, BillDao billDao) {
        this.appointmentDao = appointmentDao;
        this.patientDao = patientDao;
        this.doctorDao = doctorDao;
        this.billDao = billDao;
    }

    public Appointment bookAppointment(int patientId, int doctorId, LocalDateTime appointmentTime,
                                       String reason, String notes) {
        patientDao.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient #" + patientId + " not found."));
        Doctor doctor = doctorDao.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor #" + doctorId + " not found."));

        if (!doctor.isAvailable()) {
            throw new ValidationException(doctor.getFullName() + " is currently unavailable for bookings.");
        }
        if (appointmentTime == null) {
            throw new ValidationException("Appointment date/time is required.");
        }
        String cleanReason = ValidationUtils.requireNonBlank(reason, "Visit reason");

        LocalDateTime windowStart = appointmentTime.minusMinutes(SLOT_BUFFER_MINUTES);
        LocalDateTime windowEnd = appointmentTime.plusMinutes(SLOT_BUFFER_MINUTES);
        if (appointmentDao.existsConflict(doctorId, windowStart, windowEnd)) {
            throw new ValidationException(doctor.getFullName() + " already has a scheduled appointment within 30 minutes of " + appointmentTime);
        }

        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setDoctorId(doctorId);
        appointment.setAppointmentTime(appointmentTime);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setReason(cleanReason);
        appointment.setNotes(notes != null ? notes.trim() : null);

        return appointmentDao.create(appointment);
    }

    public Bill completeAppointment(int appointmentId, String notes, boolean generateConsultationBill) {
        Appointment appt = getAppointment(appointmentId);
        if (appt.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new ValidationException("Only SCHEDULED appointments can be completed.");
        }
        appointmentDao.updateStatus(appointmentId, AppointmentStatus.COMPLETED, notes);

        if (!generateConsultationBill) {
            return null;
        }

        Doctor doctor = doctorDao.findById(appt.getDoctorId())
                .orElseThrow(() -> new EntityNotFoundException("Doctor #" + appt.getDoctorId() + " not found."));

        Bill bill = new Bill();
        bill.setPatientId(appt.getPatientId());
        bill.setAppointmentId(appointmentId);
        bill.setIssuedAt(LocalDateTime.now());
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setPaymentStatus(PaymentStatus.UNPAID);

        BillItem consultationItem = new BillItem(
                "Consultation - " + doctor.getFullName() + " (" + doctor.getSpecialization() + ")",
                1,
                doctor.getConsultationFee());
        bill.setItems(List.of(consultationItem));
        bill.setTotalAmount(consultationItem.getLineTotal());
        return billDao.create(bill);
    }

    public void cancelAppointment(int appointmentId, String reasonNote) {
        Appointment appt = getAppointment(appointmentId);
        if (appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ValidationException("Completed appointments cannot be cancelled.");
        }
        appointmentDao.updateStatus(appointmentId, AppointmentStatus.CANCELLED, reasonNote);
    }

    public Appointment getAppointment(int appointmentId) {
        return appointmentDao.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment #" + appointmentId + " not found."));
    }

    public List<Appointment> listAppointments() {
        return appointmentDao.findAll();
    }

    public List<Appointment> listByPatient(int patientId) {
        return appointmentDao.findByPatient(patientId);
    }

    public List<Appointment> listByDoctor(int doctorId) {
        return appointmentDao.findByDoctor(doctorId);
    }
}
