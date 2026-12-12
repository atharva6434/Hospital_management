package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.BillDao;
import com.hospital.exception.DataAccessException;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Bill;
import com.hospital.model.BillItem;
import com.hospital.model.PaymentStatus;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcBillDao implements BillDao {
    private static final String BASE_SELECT =
            "SELECT b.bill_id, b.patient_id, CONCAT(p.first_name, ' ', p.last_name) AS patient_name, " +
            "b.appointment_id, b.admission_id, b.total_amount, b.paid_amount, b.payment_status, b.issued_at, b.paid_at " +
            "FROM bills b JOIN patients p ON b.patient_id = p.patient_id";

    private final ConnectionManager connectionManager;

    public JdbcBillDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Bill create(Bill bill) {
        return connectionManager.executeInTransaction(conn -> insertBillWithItems(conn, bill));
    }

    static Bill insertBillWithItems(Connection conn, Bill bill) throws SQLException {
        String insertBillSql = "INSERT INTO bills (patient_id, appointment_id, admission_id, total_amount, " +
                "paid_amount, payment_status, issued_at, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertBillSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, bill.getPatientId());
            JdbcHelper.setNullableInt(ps, 2, bill.getAppointmentId());
            JdbcHelper.setNullableInt(ps, 3, bill.getAdmissionId());
            ps.setBigDecimal(4, bill.getTotalAmount());
            ps.setBigDecimal(5, bill.getPaidAmount());
            ps.setString(6, bill.getPaymentStatus().name());
            ps.setTimestamp(7, JdbcHelper.toTimestamp(bill.getIssuedAt() != null ? bill.getIssuedAt() : LocalDateTime.now()));
            ps.setTimestamp(8, JdbcHelper.toTimestamp(bill.getPaidAt()));
            ps.executeUpdate();
            bill.setBillId(JdbcHelper.extractGeneratedId(ps, "Bill"));
        }

        if (!bill.getItems().isEmpty()) {
            String insertItemSql = "INSERT INTO bill_items (bill_id, description, quantity, unit_price, line_total) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement itemPs = conn.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS)) {
                for (BillItem item : bill.getItems()) {
                    item.setBillId(bill.getBillId());
                    itemPs.setInt(1, bill.getBillId());
                    itemPs.setString(2, item.getDescription());
                    itemPs.setInt(3, item.getQuantity());
                    itemPs.setBigDecimal(4, item.getUnitPrice());
                    itemPs.setBigDecimal(5, item.getLineTotal());
                    itemPs.executeUpdate();
                    item.setBillItemId(JdbcHelper.extractGeneratedId(itemPs, "BillItem"));
                }
            }
        }
        return bill;
    }

    @Override
    public Optional<Bill> findById(int billId) {
        String sql = BASE_SELECT + " WHERE b.bill_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Bill bill = mapRow(rs);
                bill.setItems(loadItems(conn, bill.getBillId()));
                return Optional.of(bill);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find bill #" + billId, e);
        }
    }

    @Override
    public List<Bill> findAll() {
        return queryBills(BASE_SELECT + " ORDER BY b.issued_at DESC, b.bill_id DESC", null);
    }

    @Override
    public List<Bill> findByPatient(int patientId) {
        return queryBills(BASE_SELECT + " WHERE b.patient_id = ? ORDER BY b.issued_at DESC, b.bill_id DESC", patientId);
    }

    @Override
    public Bill recordPayment(int billId, BigDecimal paymentAmount, LocalDateTime paidAt) {
        return connectionManager.executeInTransaction(conn -> {
            String selectForUpdate = "SELECT total_amount, paid_amount FROM bills WHERE bill_id = ? FOR UPDATE";
            BigDecimal total;
            BigDecimal alreadyPaid;
            try (PreparedStatement ps = conn.prepareStatement(selectForUpdate)) {
                ps.setInt(1, billId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new EntityNotFoundException("Bill #" + billId + " not found.");
                    }
                    total = rs.getBigDecimal("total_amount");
                    alreadyPaid = rs.getBigDecimal("paid_amount");
                }
            }

            BigDecimal newPaid = alreadyPaid.add(paymentAmount);
            if (newPaid.compareTo(total) > 0) {
                throw new ValidationException("Payment of " + paymentAmount + " exceeds remaining balance of " + total.subtract(alreadyPaid));
            }
            PaymentStatus status = newPaid.compareTo(total) == 0 ? PaymentStatus.PAID
                    : (newPaid.compareTo(BigDecimal.ZERO) > 0 ? PaymentStatus.PARTIAL : PaymentStatus.UNPAID);
            LocalDateTime effectivePaidAt = status == PaymentStatus.PAID ? paidAt : null;

            String updateSql = "UPDATE bills SET paid_amount = ?, payment_status = ?, paid_at = ? WHERE bill_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setBigDecimal(1, newPaid);
                ps.setString(2, status.name());
                ps.setTimestamp(3, JdbcHelper.toTimestamp(effectivePaidAt));
                ps.setInt(4, billId);
                ps.executeUpdate();
            }

            String reloadSql = BASE_SELECT + " WHERE b.bill_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(reloadSql)) {
                ps.setInt(1, billId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    Bill updated = mapRow(rs);
                    updated.setItems(loadItems(conn, billId));
                    return updated;
                }
            }
        });
    }

    private List<Bill> queryBills(String sql, Integer patientId) {
        List<Bill> bills = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (patientId != null) {
                ps.setInt(1, patientId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Bill b = mapRow(rs);
                    b.setItems(loadItems(conn, b.getBillId()));
                    bills.add(b);
                }
            }
            return bills;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query bills", e);
        }
    }

    private List<BillItem> loadItems(Connection conn, int billId) throws SQLException {
        String sql = "SELECT bill_item_id, bill_id, description, quantity, unit_price, line_total " +
                "FROM bill_items WHERE bill_id = ? ORDER BY bill_item_id";
        List<BillItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BillItem item = new BillItem();
                    item.setBillItemId(rs.getInt("bill_item_id"));
                    item.setBillId(rs.getInt("bill_id"));
                    item.setDescription(rs.getString("description"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setUnitPrice(rs.getBigDecimal("unit_price"));
                    item.setLineTotal(rs.getBigDecimal("line_total"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private Bill mapRow(ResultSet rs) throws SQLException {
        Bill b = new Bill();
        b.setBillId(rs.getInt("bill_id"));
        b.setPatientId(rs.getInt("patient_id"));
        b.setPatientName(rs.getString("patient_name"));
        b.setAppointmentId(JdbcHelper.getNullableInt(rs, "appointment_id"));
        b.setAdmissionId(JdbcHelper.getNullableInt(rs, "admission_id"));
        b.setTotalAmount(rs.getBigDecimal("total_amount"));
        b.setPaidAmount(rs.getBigDecimal("paid_amount"));
        b.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
        b.setIssuedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("issued_at")));
        b.setPaidAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("paid_at")));
        return b;
    }
}
