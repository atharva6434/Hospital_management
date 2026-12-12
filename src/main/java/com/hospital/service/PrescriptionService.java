package com.hospital.service;

import com.hospital.dao.DoctorDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Prescription;
import com.hospital.model.PrescriptionItem;
import com.hospital.util.ValidationUtils;

import java.time.LocalDateTime;
import java.util.List;

public class PrescriptionService {
    private final PrescriptionDao prescriptionDao;
    private final PatientDao patientDao;
    private final DoctorDao doctorDao;

    public PrescriptionService(PrescriptionDao prescriptionDao, PatientDao patientDao, DoctorDao doctorDao) {
        this.prescriptionDao = prescriptionDao;
        this.patientDao = patientDao;
        this.doctorDao = doctorDao;
    }

    public Prescription createPrescription(Prescription prescription) {
        if (prescription == null) {
            throw new ValidationException("Prescription details are required.");
        }
        patientDao.findById(prescription.getPatientId())
                .orElseThrow(() -> new EntityNotFoundException("Patient #" + prescription.getPatientId() + " not found."));
        doctorDao.findById(prescription.getDoctorId())
                .orElseThrow(() -> new EntityNotFoundException("Doctor #" + prescription.getDoctorId() + " not found."));

        prescription.setDiagnosis(ValidationUtils.requireNonBlank(prescription.getDiagnosis(), "Diagnosis"));
        if (prescription.getItems() == null || prescription.getItems().isEmpty()) {
            throw new ValidationException("Prescription must include at least one medication item.");
        }
        for (PrescriptionItem item : prescription.getItems()) {
            item.setMedicationName(ValidationUtils.requireNonBlank(item.getMedicationName(), "Medication name"));
            item.setDosage(ValidationUtils.requireNonBlank(item.getDosage(), "Dosage"));
            item.setFrequency(ValidationUtils.requireNonBlank(item.getFrequency(), "Frequency"));
            ValidationUtils.requirePositiveInt(item.getDurationDays(), "Duration days");
        }
        if (prescription.getPrescribedAt() == null) {
            prescription.setPrescribedAt(LocalDateTime.now());
        }
        return prescriptionDao.create(prescription);
    }

    public List<Prescription> listPrescriptions() {
        return prescriptionDao.findAll();
    }

    public List<Prescription> listByPatient(int patientId) {
        return prescriptionDao.findByPatient(patientId);
    }
}
