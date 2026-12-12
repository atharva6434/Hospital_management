package com.hospital.dao;

import com.hospital.model.Admission;
import com.hospital.model.Bill;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AdmissionDao {
    Admission admitPatient(Admission admission);
    Optional<Admission> findById(int admissionId);
    Optional<Admission> findActiveByPatient(int patientId);
    List<Admission> findAll();
    List<Admission> findActive();
    Bill dischargePatient(int admissionId, LocalDateTime dischargedAt, String notes, Bill finalBill);
}
