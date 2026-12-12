package com.hospital.service;

import com.hospital.dao.BillDao;
import com.hospital.dao.PatientDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Bill;
import com.hospital.model.BillItem;
import com.hospital.model.PaymentStatus;
import com.hospital.util.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class BillingService {
    private final BillDao billDao;
    private final PatientDao patientDao;

    public BillingService(BillDao billDao, PatientDao patientDao) {
        this.billDao = billDao;
        this.patientDao = patientDao;
    }

    public Bill createBill(int patientId, Integer appointmentId, Integer admissionId, List<BillItem> items) {
        patientDao.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient #" + patientId + " not found."));
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Bill must contain at least one line item.");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (BillItem item : items) {
            item.setDescription(ValidationUtils.requireNonBlank(item.getDescription(), "Item description"));
            ValidationUtils.requirePositiveInt(item.getQuantity(), "Item quantity");
            ValidationUtils.requireNonNegative(item.getUnitPrice(), "Item unit price");
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            item.setLineTotal(lineTotal);
            total = total.add(lineTotal);
        }

        Bill bill = new Bill();
        bill.setPatientId(patientId);
        bill.setAppointmentId(appointmentId);
        bill.setAdmissionId(admissionId);
        bill.setItems(items);
        bill.setTotalAmount(total);
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setPaymentStatus(total.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.PAID : PaymentStatus.UNPAID);
        bill.setIssuedAt(LocalDateTime.now());
        return billDao.create(bill);
    }

    public Bill recordPayment(int billId, BigDecimal paymentAmount) {
        ValidationUtils.requirePositive(paymentAmount, "Payment amount");
        return billDao.recordPayment(billId, paymentAmount, LocalDateTime.now());
    }

    public Bill getBill(int billId) {
        return billDao.findById(billId)
                .orElseThrow(() -> new EntityNotFoundException("Bill #" + billId + " not found."));
    }

    public List<Bill> listBills() {
        return billDao.findAll();
    }

    public List<Bill> listByPatient(int patientId) {
        return billDao.findByPatient(patientId);
    }
}
