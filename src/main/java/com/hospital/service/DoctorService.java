package com.hospital.service;

import com.hospital.dao.DepartmentDao;
import com.hospital.dao.DoctorDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Doctor;
import com.hospital.util.ValidationUtils;

import java.util.List;

public class DoctorService {
    private final DoctorDao doctorDao;
    private final DepartmentDao departmentDao;

    public DoctorService(DoctorDao doctorDao, DepartmentDao departmentDao) {
        this.doctorDao = doctorDao;
        this.departmentDao = departmentDao;
    }

    public Doctor registerDoctor(Doctor doctor) {
        validate(doctor);
        return doctorDao.create(doctor);
    }

    public Doctor updateDoctor(Doctor doctor) {
        getDoctor(doctor.getDoctorId());
        validate(doctor);
        if (!doctorDao.update(doctor)) {
            throw new EntityNotFoundException("Doctor #" + doctor.getDoctorId() + " not found.");
        }
        return doctor;
    }

    public Doctor getDoctor(int doctorId) {
        return doctorDao.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor #" + doctorId + " not found."));
    }

    public List<Doctor> listDoctors() {
        return doctorDao.findAll();
    }

    public List<Doctor> listByDepartment(int departmentId) {
        return doctorDao.findByDepartment(departmentId);
    }

    public List<Doctor> searchDoctors(String query) {
        if (query == null || query.trim().isEmpty()) {
            return listDoctors();
        }
        return doctorDao.search(query);
    }

    public void deleteDoctor(int doctorId) {
        if (!doctorDao.delete(doctorId)) {
            throw new EntityNotFoundException("Doctor #" + doctorId + " not found.");
        }
    }

    private void validate(Doctor doctor) {
        if (doctor == null) {
            throw new ValidationException("Doctor details are required.");
        }
        doctor.setFirstName(ValidationUtils.requireNonBlank(doctor.getFirstName(), "First name"));
        doctor.setLastName(ValidationUtils.requireNonBlank(doctor.getLastName(), "Last name"));
        doctor.setSpecialization(ValidationUtils.requireNonBlank(doctor.getSpecialization(), "Specialization"));
        doctor.setLicenseNumber(ValidationUtils.requireNonBlank(doctor.getLicenseNumber(), "License number"));
        doctor.setPhone(ValidationUtils.validatePhone(doctor.getPhone(), "Phone"));
        doctor.setEmail(ValidationUtils.validateRequiredEmail(doctor.getEmail(), "Email"));
        ValidationUtils.requireNonNegative(doctor.getConsultationFee(), "Consultation fee");
        departmentDao.findById(doctor.getDepartmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department #" + doctor.getDepartmentId() + " not found."));
    }
}
