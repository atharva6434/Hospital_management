package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.PatientDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Gender;
import com.hospital.model.Patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcPatientDao implements PatientDao {
    private static final String BASE_SELECT =
            "SELECT patient_id, first_name, last_name, date_of_birth, gender, blood_group, phone, email, " +
            "address, emergency_contact_name, emergency_contact_phone, created_at FROM patients";

    private final ConnectionManager connectionManager;

    public JdbcPatientDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Patient create(Patient patient) {
        String sql = "INSERT INTO patients (first_name, last_name, date_of_birth, gender, blood_group, phone, " +
                "email, address, emergency_contact_name, emergency_contact_phone) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPatient(ps, patient);
            ps.executeUpdate();
            patient.setPatientId(JdbcHelper.extractGeneratedId(ps, "Patient"));
            return patient;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create patient: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Patient> findById(int patientId) {
        String sql = BASE_SELECT + " WHERE patient_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find patient #" + patientId, e);
        }
    }

    @Override
    public List<Patient> findAll() {
        String sql = BASE_SELECT + " ORDER BY patient_id DESC";
        return queryList(sql, null);
    }

    @Override
    public List<Patient> search(String query) {
        String sql = BASE_SELECT +
                " WHERE LOWER(first_name) LIKE ? OR LOWER(last_name) LIKE ? " +
                "OR phone LIKE ? OR LOWER(blood_group) LIKE ? ORDER BY last_name, first_name";
        String pattern = "%" + query.trim().toLowerCase() + "%";
        return queryList(sql, pattern);
    }

    @Override
    public boolean update(Patient patient) {
        String sql = "UPDATE patients SET first_name = ?, last_name = ?, date_of_birth = ?, gender = ?, " +
                "blood_group = ?, phone = ?, email = ?, address = ?, emergency_contact_name = ?, " +
                "emergency_contact_phone = ? WHERE patient_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPatient(ps, patient);
            ps.setInt(11, patient.getPatientId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update patient #" + patient.getPatientId(), e);
        }
    }

    @Override
    public boolean delete(int patientId) {
        String sql = "DELETE FROM patients WHERE patient_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete patient #" + patientId, e);
        }
    }

    private List<Patient> queryList(String sql, String pattern) {
        List<Patient> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (pattern != null) {
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, pattern);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query patients", e);
        }
    }

    private void bindPatient(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1, p.getFirstName());
        ps.setString(2, p.getLastName());
        ps.setDate(3, Date.valueOf(p.getDateOfBirth()));
        ps.setString(4, p.getGender().name());
        ps.setString(5, p.getBloodGroup());
        ps.setString(6, p.getPhone());
        ps.setString(7, p.getEmail());
        ps.setString(8, p.getAddress());
        ps.setString(9, p.getEmergencyContactName());
        ps.setString(10, p.getEmergencyContactPhone());
    }

    private Patient mapRow(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setPatientId(rs.getInt("patient_id"));
        p.setFirstName(rs.getString("first_name"));
        p.setLastName(rs.getString("last_name"));
        Date dob = rs.getDate("date_of_birth");
        if (dob != null) {
            p.setDateOfBirth(dob.toLocalDate());
        }
        p.setGender(Gender.valueOf(rs.getString("gender")));
        p.setBloodGroup(rs.getString("blood_group"));
        p.setPhone(rs.getString("phone"));
        p.setEmail(rs.getString("email"));
        p.setAddress(rs.getString("address"));
        p.setEmergencyContactName(rs.getString("emergency_contact_name"));
        p.setEmergencyContactPhone(rs.getString("emergency_contact_phone"));
        p.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        return p;
    }
}
