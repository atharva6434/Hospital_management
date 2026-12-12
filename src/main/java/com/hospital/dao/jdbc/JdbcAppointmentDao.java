package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.AppointmentDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAppointmentDao implements AppointmentDao {
    private static final String BASE_SELECT =
            "SELECT a.appointment_id, a.patient_id, CONCAT(p.first_name, ' ', p.last_name) AS patient_name, " +
            "a.doctor_id, CONCAT('Dr. ', doc.first_name, ' ', doc.last_name) AS doctor_name, " +
            "a.appointment_time, a.status, a.reason, a.notes, a.created_at " +
            "FROM appointments a " +
            "JOIN patients p ON a.patient_id = p.patient_id " +
            "JOIN doctors doc ON a.doctor_id = doc.doctor_id";

    private final ConnectionManager connectionManager;

    public JdbcAppointmentDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Appointment create(Appointment appointment) {
        String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_time, status, reason, notes) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, appointment.getPatientId());
            ps.setInt(2, appointment.getDoctorId());
            ps.setTimestamp(3, JdbcHelper.toTimestamp(appointment.getAppointmentTime()));
            ps.setString(4, appointment.getStatus().name());
            ps.setString(5, appointment.getReason());
            ps.setString(6, appointment.getNotes());
            ps.executeUpdate();
            appointment.setAppointmentId(JdbcHelper.extractGeneratedId(ps, "Appointment"));
            return appointment;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Appointment> findById(int appointmentId) {
        String sql = BASE_SELECT + " WHERE a.appointment_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find appointment #" + appointmentId, e);
        }
    }

    @Override
    public List<Appointment> findAll() {
        return queryByFilter(BASE_SELECT + " ORDER BY a.appointment_time DESC", null);
    }

    @Override
    public List<Appointment> findByPatient(int patientId) {
        return queryByFilter(BASE_SELECT + " WHERE a.patient_id = ? ORDER BY a.appointment_time DESC", patientId);
    }

    @Override
    public List<Appointment> findByDoctor(int doctorId) {
        return queryByFilter(BASE_SELECT + " WHERE a.doctor_id = ? ORDER BY a.appointment_time DESC", doctorId);
    }

    @Override
    public boolean existsConflict(int doctorId, LocalDateTime windowStart, LocalDateTime windowEnd) {
        String sql = "SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND status = 'SCHEDULED' " +
                "AND appointment_time BETWEEN ? AND ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setTimestamp(2, Timestamp.valueOf(windowStart));
            ps.setTimestamp(3, Timestamp.valueOf(windowEnd));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check appointment conflicts", e);
        }
    }

    @Override
    public boolean updateStatus(int appointmentId, AppointmentStatus status, String notes) {
        String sql = "UPDATE appointments SET status = ?, notes = COALESCE(?, notes) WHERE appointment_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, notes);
            ps.setInt(3, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update appointment #" + appointmentId, e);
        }
    }

    @Override
    public boolean delete(int appointmentId) {
        String sql = "DELETE FROM appointments WHERE appointment_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete appointment #" + appointmentId, e);
        }
    }

    private List<Appointment> queryByFilter(String sql, Integer idFilter) {
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idFilter != null) {
                ps.setInt(1, idFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query appointments", e);
        }
    }

    private Appointment mapRow(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setAppointmentId(rs.getInt("appointment_id"));
        a.setPatientId(rs.getInt("patient_id"));
        a.setPatientName(rs.getString("patient_name"));
        a.setDoctorId(rs.getInt("doctor_id"));
        a.setDoctorName(rs.getString("doctor_name"));
        a.setAppointmentTime(JdbcHelper.toLocalDateTime(rs.getTimestamp("appointment_time")));
        a.setStatus(AppointmentStatus.valueOf(rs.getString("status")));
        a.setReason(rs.getString("reason"));
        a.setNotes(rs.getString("notes"));
        a.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        return a;
    }
}
