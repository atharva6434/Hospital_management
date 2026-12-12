package com.hospital.dao;

import com.hospital.model.Prescription;

import java.util.List;
import java.util.Optional;

public interface PrescriptionDao {
    Prescription create(Prescription prescription);
    Optional<Prescription> findById(int prescriptionId);
    List<Prescription> findAll();
    List<Prescription> findByPatient(int patientId);
}
