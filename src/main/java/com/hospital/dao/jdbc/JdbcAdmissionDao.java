package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.AdmissionDao;
import com.hospital.exception.DataAccessException;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.ValidationException;
import com.hospital.model.Admission;
import com.hospital.model.AdmissionStatus;
import com.hospital.model.Bill;
import com.hospital.model.RoomStatus;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAdmissionDao implements AdmissionDao {
    private static final String BASE_SELECT =
            "SELECT a.admission_id, a.patient_id, CONCAT(p.first_name, ' ', p.last_name) AS patient_name, " +
            "a.room_id, r.room_number, r.daily_rate AS room_daily_rate, " +
            "a.attending_doctor_id, CONCAT('Dr. ', doc.first_name, ' ', doc.last_name) AS attending_doctor_name, " +
            "a.admitted_at, a.discharged_at, a.diagnosis, a.status, a.notes " +
            "FROM admissions a " +
            "JOIN patients p ON a.patient_id = p.patient_id " +
            "JOIN rooms r ON a.room_id = r.room_id " +
            "JOIN doctors doc ON a.attending_doctor_id = doc.doctor_id";

    private final ConnectionManager connectionManager;

    public JdbcAdmissionDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Admission admitPatient(Admission admission) {
        return connectionManager.executeInTransaction(conn -> {
            // Lock room row and verify availability inside the transaction
            String lockRoomSql = "SELECT status FROM rooms WHERE room_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(lockRoomSql)) {
                ps.setInt(1, admission.getRoomId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new EntityNotFoundException("Room #" + admission.getRoomId() + " not found.");
                    }
                    if (!RoomStatus.AVAILABLE.name().equals(rs.getString("status"))) {
                        throw new ValidationException("Room #" + admission.getRoomId() + " is not available.");
                    }
                }
            }

            String insertSql = "INSERT INTO admissions (patient_id, room_id, attending_doctor_id, admitted_at, diagnosis, status, notes) " +
                    "VALUES (?, ?, ?, ?, ?, 'ADMITTED', ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, admission.getPatientId());
                ps.setInt(2, admission.getRoomId());
                ps.setInt(3, admission.getAttendingDoctorId());
                ps.setTimestamp(4, JdbcHelper.toTimestamp(
                        admission.getAdmittedAt() != null ? admission.getAdmittedAt() : LocalDateTime.now()));
                ps.setString(5, admission.getDiagnosis());
                ps.setString(6, admission.getNotes());
                ps.executeUpdate();
                admission.setAdmissionId(JdbcHelper.extractGeneratedId(ps, "Admission"));
                admission.setStatus(AdmissionStatus.ADMITTED);
            }

            String updateRoomSql = "UPDATE rooms SET status = 'OCCUPIED' WHERE room_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateRoomSql)) {
                ps.setInt(1, admission.getRoomId());
                ps.executeUpdate();
            }

            return admission;
        });
    }

    @Override
    public Optional<Admission> findById(int admissionId) {
        String sql = BASE_SELECT + " WHERE a.admission_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, admissionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find admission #" + admissionId, e);
        }
    }

    @Override
    public Optional<Admission> findActiveByPatient(int patientId) {
        String sql = BASE_SELECT + " WHERE a.patient_id = ? AND a.status = 'ADMITTED'";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check active admission for patient #" + patientId, e);
        }
    }

    @Override
    public List<Admission> findAll() {
        return queryList(BASE_SELECT + " ORDER BY a.admitted_at DESC");
    }

    @Override
    public List<Admission> findActive() {
        return queryList(BASE_SELECT + " WHERE a.status = 'ADMITTED' ORDER BY a.admitted_at DESC");
    }

    @Override
    public Bill dischargePatient(int admissionId, LocalDateTime dischargedAt, String notes, Bill finalBill) {
        return connectionManager.executeInTransaction(conn -> {
            String lockSql = "SELECT room_id, status FROM admissions WHERE admission_id = ? FOR UPDATE";
            int roomId;
            try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                ps.setInt(1, admissionId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new EntityNotFoundException("Admission #" + admissionId + " not found.");
                    }
                    if (!AdmissionStatus.ADMITTED.name().equals(rs.getString("status"))) {
                        throw new ValidationException("Admission #" + admissionId + " is already discharged.");
                    }
                    roomId = rs.getInt("room_id");
                }
            }

            String updateAdmSql = "UPDATE admissions SET status = 'DISCHARGED', discharged_at = ?, notes = COALESCE(?, notes) " +
                    "WHERE admission_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateAdmSql)) {
                ps.setTimestamp(1, JdbcHelper.toTimestamp(dischargedAt));
                ps.setString(2, notes);
                ps.setInt(3, admissionId);
                ps.executeUpdate();
            }

            String freeRoomSql = "UPDATE rooms SET status = 'AVAILABLE' WHERE room_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(freeRoomSql)) {
                ps.setInt(1, roomId);
                ps.executeUpdate();
            }

            if (finalBill != null) {
                finalBill.setAdmissionId(admissionId);
                return JdbcBillDao.insertBillWithItems(conn, finalBill);
            }
            return null;
        });
    }

    private List<Admission> queryList(String sql) {
        List<Admission> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list admissions", e);
        }
    }

    private Admission mapRow(ResultSet rs) throws SQLException {
        Admission a = new Admission();
        a.setAdmissionId(rs.getInt("admission_id"));
        a.setPatientId(rs.getInt("patient_id"));
        a.setPatientName(rs.getString("patient_name"));
        a.setRoomId(rs.getInt("room_id"));
        a.setRoomNumber(rs.getString("room_number"));
        a.setRoomDailyRate(rs.getBigDecimal("room_daily_rate"));
        a.setAttendingDoctorId(rs.getInt("attending_doctor_id"));
        a.setAttendingDoctorName(rs.getString("attending_doctor_name"));
        a.setAdmittedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("admitted_at")));
        a.setDischargedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("discharged_at")));
        a.setDiagnosis(rs.getString("diagnosis"));
        a.setStatus(AdmissionStatus.valueOf(rs.getString("status")));
        a.setNotes(rs.getString("notes"));
        return a;
    }
}
