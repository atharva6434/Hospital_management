package com.hospital.service;

import com.hospital.dao.PatientDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Patient;
import com.hospital.util.ValidationUtils;

import java.time.LocalDate;
import java.util.List;

public class PatientService {
    private final PatientDao patientDao;

    public PatientService(PatientDao patientDao) {
        this.patientDao = patientDao;
    }

    public Patient registerPatient(Patient patient) {
        validate(patient);
        return patientDao.create(patient);
    }

    public Patient updatePatient(Patient patient) {
        getPatient(patient.getPatientId());
        validate(patient);
        if (!patientDao.update(patient)) {
            throw new EntityNotFoundException("Patient #" + patient.getPatientId() + " not found.");
        }
        return patient;
    }

    public Patient getPatient(int patientId) {
        return patientDao.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient #" + patientId + " not found."));
    }

    public List<Patient> listPatients() {
        return patientDao.findAll();
    }

    public List<Patient> searchPatients(String query) {
        if (query == null || query.trim().isEmpty()) {
            return listPatients();
        }
        return patientDao.search(query);
    }

    public void deletePatient(int patientId) {
        if (!patientDao.delete(patientId)) {
            throw new EntityNotFoundException("Patient #" + patientId + " not found.");
        }
    }

    private void validate(Patient patient) {
        if (patient == null) {
            throw new ValidationException("Patient details are required.");
        }
        patient.setFirstName(ValidationUtils.requireNonBlank(patient.getFirstName(), "First name"));
        patient.setLastName(ValidationUtils.requireNonBlank(patient.getLastName(), "Last name"));
        if (patient.getDateOfBirth() == null || patient.getDateOfBirth().isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth must be a valid past or current date.");
        }
        if (patient.getGender() == null) {
            throw new ValidationException("Gender is required.");
        }
        patient.setBloodGroup(ValidationUtils.validateBloodGroup(patient.getBloodGroup()));
        patient.setPhone(ValidationUtils.validatePhone(patient.getPhone(), "Phone"));
        patient.setEmail(ValidationUtils.validateOptionalEmail(patient.getEmail(), "Email"));
        if (patient.getEmergencyContactPhone() != null && !patient.getEmergencyContactPhone().trim().isEmpty()) {
            patient.setEmergencyContactPhone(
                    ValidationUtils.validatePhone(patient.getEmergencyContactPhone(), "Emergency contact phone"));
        }
    }
}
