package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.PrescriptionDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Prescription;
import com.hospital.model.PrescriptionItem;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcPrescriptionDao implements PrescriptionDao {
    private static final String BASE_SELECT =
            "SELECT pr.prescription_id, pr.patient_id, CONCAT(p.first_name, ' ', p.last_name) AS patient_name, " +
            "pr.doctor_id, CONCAT('Dr. ', doc.first_name, ' ', doc.last_name) AS doctor_name, " +
            "pr.appointment_id, pr.prescribed_at, pr.diagnosis, pr.instructions " +
            "FROM prescriptions pr " +
            "JOIN patients p ON pr.patient_id = p.patient_id " +
            "JOIN doctors doc ON pr.doctor_id = doc.doctor_id";

    private final ConnectionManager connectionManager;

    public JdbcPrescriptionDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Prescription create(Prescription prescription) {
        return connectionManager.executeInTransaction(conn -> {
            String insertSql = "INSERT INTO prescriptions (patient_id, doctor_id, appointment_id, prescribed_at, diagnosis, instructions) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, prescription.getPatientId());
                ps.setInt(2, prescription.getDoctorId());
                JdbcHelper.setNullableInt(ps, 3, prescription.getAppointmentId());
                ps.setTimestamp(4, JdbcHelper.toTimestamp(
                        prescription.getPrescribedAt() != null ? prescription.getPrescribedAt() : LocalDateTime.now()));
                ps.setString(5, prescription.getDiagnosis());
                ps.setString(6, prescription.getInstructions());
                ps.executeUpdate();
                prescription.setPrescriptionId(JdbcHelper.extractGeneratedId(ps, "Prescription"));
            }

            if (!prescription.getItems().isEmpty()) {
                String itemSql = "INSERT INTO prescription_items (prescription_id, medication_name, dosage, frequency, duration_days) " +
                        "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement itemPs = conn.prepareStatement(itemSql, Statement.RETURN_GENERATED_KEYS)) {
                    for (PrescriptionItem item : prescription.getItems()) {
                        item.setPrescriptionId(prescription.getPrescriptionId());
                        itemPs.setInt(1, prescription.getPrescriptionId());
                        itemPs.setString(2, item.getMedicationName());
                        itemPs.setString(3, item.getDosage());
                        itemPs.setString(4, item.getFrequency());
                        itemPs.setInt(5, item.getDurationDays());
                        itemPs.executeUpdate();
                        item.setItemId(JdbcHelper.extractGeneratedId(itemPs, "PrescriptionItem"));
                    }
                }
            }
            return prescription;
        });
    }

    @Override
    public Optional<Prescription> findById(int prescriptionId) {
        String sql = BASE_SELECT + " WHERE pr.prescription_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, prescriptionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Prescription pr = mapRow(rs);
                pr.setItems(loadItems(conn, pr.getPrescriptionId()));
                return Optional.of(pr);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find prescription #" + prescriptionId, e);
        }
    }

    @Override
    public List<Prescription> findAll() {
        return queryList(BASE_SELECT + " ORDER BY pr.prescribed_at DESC, pr.prescription_id DESC", null);
    }

    @Override
    public List<Prescription> findByPatient(int patientId) {
        return queryList(BASE_SELECT + " WHERE pr.patient_id = ? ORDER BY pr.prescribed_at DESC, pr.prescription_id DESC", patientId);
    }

    private List<Prescription> queryList(String sql, Integer patientId) {
        List<Prescription> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (patientId != null) {
                ps.setInt(1, patientId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Prescription pr = mapRow(rs);
                    pr.setItems(loadItems(conn, pr.getPrescriptionId()));
                    list.add(pr);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query prescriptions", e);
        }
    }

    private List<PrescriptionItem> loadItems(Connection conn, int prescriptionId) throws SQLException {
        String sql = "SELECT item_id, prescription_id, medication_name, dosage, frequency, duration_days " +
                "FROM prescription_items WHERE prescription_id = ? ORDER BY item_id";
        List<PrescriptionItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, prescriptionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PrescriptionItem item = new PrescriptionItem();
                    item.setItemId(rs.getInt("item_id"));
                    item.setPrescriptionId(rs.getInt("prescription_id"));
                    item.setMedicationName(rs.getString("medication_name"));
                    item.setDosage(rs.getString("dosage"));
                    item.setFrequency(rs.getString("frequency"));
                    item.setDurationDays(rs.getInt("duration_days"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private Prescription mapRow(ResultSet rs) throws SQLException {
        Prescription pr = new Prescription();
        pr.setPrescriptionId(rs.getInt("prescription_id"));
        pr.setPatientId(rs.getInt("patient_id"));
        pr.setPatientName(rs.getString("patient_name"));
        pr.setDoctorId(rs.getInt("doctor_id"));
        pr.setDoctorName(rs.getString("doctor_name"));
        pr.setAppointmentId(JdbcHelper.getNullableInt(rs, "appointment_id"));
        pr.setPrescribedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("prescribed_at")));
        pr.setDiagnosis(rs.getString("diagnosis"));
        pr.setInstructions(rs.getString("instructions"));
        return pr;
    }
}
