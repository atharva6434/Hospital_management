package com.hospital.dao;

import com.hospital.model.Bill;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BillDao {
    Bill create(Bill bill);
    Optional<Bill> findById(int billId);
    List<Bill> findAll();
    List<Bill> findByPatient(int patientId);
    Bill recordPayment(int billId, BigDecimal paymentAmount, LocalDateTime paidAt);
}
