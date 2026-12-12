package com.hospital.dao;

import com.hospital.model.Patient;

import java.util.List;
import java.util.Optional;

public interface PatientDao {
    Patient create(Patient patient);
    Optional<Patient> findById(int patientId);
    List<Patient> findAll();
    List<Patient> search(String query);
    boolean update(Patient patient);
    boolean delete(int patientId);
}
