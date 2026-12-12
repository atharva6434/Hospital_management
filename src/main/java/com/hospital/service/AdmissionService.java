package com.hospital.service;

import com.hospital.dao.AdmissionDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.RoomDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.*;
import com.hospital.util.ValidationUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AdmissionService {
    private final AdmissionDao admissionDao;
    private final PatientDao patientDao;
    private final DoctorDao doctorDao;
    private final RoomDao roomDao;

    public AdmissionService(AdmissionDao admissionDao, PatientDao patientDao,
                            DoctorDao doctorDao, RoomDao roomDao) {
        this.admissionDao = admissionDao;
        this.patientDao = patientDao;
        this.doctorDao = doctorDao;
        this.roomDao = roomDao;
    }

    public Admission admitPatient(int patientId, int roomId, int attendingDoctorId,
                                  String diagnosis, String notes) {
        patientDao.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient #" + patientId + " not found."));
        doctorDao.findById(attendingDoctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor #" + attendingDoctorId + " not found."));
        Room room = roomDao.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room #" + roomId + " not found."));

        if (admissionDao.findActiveByPatient(patientId).isPresent()) {
            throw new ValidationException("Patient #" + patientId + " already has an active admission.");
        }
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new ValidationException("Room " + room.getRoomNumber() + " is not available (status: " + room.getStatus() + ").");
        }

        Admission admission = new Admission();
        admission.setPatientId(patientId);
        admission.setRoomId(roomId);
        admission.setAttendingDoctorId(attendingDoctorId);
        admission.setAdmittedAt(LocalDateTime.now());
        admission.setDiagnosis(ValidationUtils.requireNonBlank(diagnosis, "Admission diagnosis"));
        admission.setNotes(notes != null ? notes.trim() : null);
        admission.setStatus(AdmissionStatus.ADMITTED);

        return admissionDao.admitPatient(admission);
    }

    public Bill dischargePatient(int admissionId, LocalDateTime dischargedAt,
                                 BigDecimal additionalCharges, String additionalDescription,
                                 String dischargeNotes) {
        Admission admission = admissionDao.findById(admissionId)
                .orElseThrow(() -> new EntityNotFoundException("Admission #" + admissionId + " not found."));

        if (admission.getStatus() != AdmissionStatus.ADMITTED) {
            throw new ValidationException("Admission #" + admissionId + " is already discharged.");
        }

        LocalDateTime effectiveDischarge = dischargedAt != null ? dischargedAt : LocalDateTime.now();
        if (effectiveDischarge.isBefore(admission.getAdmittedAt())) {
            throw new ValidationException("Discharge timestamp cannot be before admission timestamp.");
        }

        Room room = roomDao.findById(admission.getRoomId())
                .orElseThrow(() -> new EntityNotFoundException("Room #" + admission.getRoomId() + " not found."));

        long hours = Duration.between(admission.getAdmittedAt(), effectiveDischarge).toHours();
        int billedDays = Math.max(1, (int) Math.ceil(hours / 24.0));

        List<BillItem> items = new ArrayList<>();
        BillItem roomCharge = new BillItem(
                "Room " + room.getRoomNumber() + " (" + room.getRoomType() + ") - " + billedDays + " day(s)",
                billedDays,
                room.getDailyRate());
        items.add(roomCharge);

        if (additionalCharges != null && additionalCharges.compareTo(BigDecimal.ZERO) > 0) {
            String desc = (additionalDescription != null && !additionalDescription.trim().isEmpty())
                    ? additionalDescription.trim()
                    : "Procedures, Medications & Lab Charges";
            items.add(new BillItem(desc, 1, additionalCharges));
        }

        BigDecimal total = items.stream()
                .map(BillItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Bill finalBill = new Bill();
        finalBill.setPatientId(admission.getPatientId());
        finalBill.setAdmissionId(admissionId);
        finalBill.setIssuedAt(effectiveDischarge);
        finalBill.setTotalAmount(total);
        finalBill.setPaidAmount(BigDecimal.ZERO);
        finalBill.setPaymentStatus(total.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.PAID : PaymentStatus.UNPAID);
        finalBill.setItems(items);

        return admissionDao.dischargePatient(admissionId, effectiveDischarge, dischargeNotes, finalBill);
    }

    public List<Admission> listActiveAdmissions() {
        return admissionDao.findActive();
    }

    public List<Admission> listAllAdmissions() {
        return admissionDao.findAll();
    }
}
