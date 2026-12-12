package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.DoctorDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Doctor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDoctorDao implements DoctorDao {
    private static final String BASE_SELECT =
            "SELECT doc.doctor_id, doc.first_name, doc.last_name, doc.specialization, doc.department_id, " +
            "dept.name AS department_name, doc.license_number, doc.phone, doc.email, doc.consultation_fee, " +
            "doc.available, doc.created_at " +
            "FROM doctors doc JOIN departments dept ON doc.department_id = dept.department_id";

    private final ConnectionManager connectionManager;

    public JdbcDoctorDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Doctor create(Doctor doctor) {
        String sql = "INSERT INTO doctors (first_name, last_name, specialization, department_id, license_number, " +
                "phone, email, consultation_fee, available) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindDoctor(ps, doctor);
            ps.executeUpdate();
            doctor.setDoctorId(JdbcHelper.extractGeneratedId(ps, "Doctor"));
            return doctor;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create doctor: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Doctor> findById(int doctorId) {
        String sql = BASE_SELECT + " WHERE doc.doctor_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find doctor #" + doctorId, e);
        }
    }

    @Override
    public List<Doctor> findAll() {
        String sql = BASE_SELECT + " ORDER BY doc.last_name, doc.first_name";
        return queryList(sql, null);
    }

    @Override
    public List<Doctor> findByDepartment(int departmentId) {
        String sql = BASE_SELECT + " WHERE doc.department_id = ? ORDER BY doc.last_name, doc.first_name";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Doctor> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list doctors by department", e);
        }
    }

    @Override
    public List<Doctor> search(String query) {
        String sql = BASE_SELECT +
                " WHERE LOWER(doc.first_name) LIKE ? OR LOWER(doc.last_name) LIKE ? " +
                "OR LOWER(doc.specialization) LIKE ? OR LOWER(dept.name) LIKE ? " +
                "ORDER BY doc.last_name, doc.first_name";
        String pattern = "%" + query.trim().toLowerCase() + "%";
        return queryList(sql, pattern);
    }

    @Override
    public boolean update(Doctor doctor) {
        String sql = "UPDATE doctors SET first_name = ?, last_name = ?, specialization = ?, department_id = ?, " +
                "license_number = ?, phone = ?, email = ?, consultation_fee = ?, available = ? WHERE doctor_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindDoctor(ps, doctor);
            ps.setInt(10, doctor.getDoctorId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update doctor #" + doctor.getDoctorId() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int doctorId) {
        String sql = "DELETE FROM doctors WHERE doctor_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete doctor #" + doctorId + ": " + e.getMessage(), e);
        }
    }

    private List<Doctor> queryList(String sql, String pattern) {
        List<Doctor> list = new ArrayList<>();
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
            throw new DataAccessException("Failed to query doctors", e);
        }
    }

    private void bindDoctor(PreparedStatement ps, Doctor doctor) throws SQLException {
        ps.setString(1, doctor.getFirstName());
        ps.setString(2, doctor.getLastName());
        ps.setString(3, doctor.getSpecialization());
        ps.setInt(4, doctor.getDepartmentId());
        ps.setString(5, doctor.getLicenseNumber());
        ps.setString(6, doctor.getPhone());
        ps.setString(7, doctor.getEmail());
        ps.setBigDecimal(8, doctor.getConsultationFee());
        ps.setBoolean(9, doctor.isAvailable());
    }

    private Doctor mapRow(ResultSet rs) throws SQLException {
        Doctor doc = new Doctor();
        doc.setDoctorId(rs.getInt("doctor_id"));
        doc.setFirstName(rs.getString("first_name"));
        doc.setLastName(rs.getString("last_name"));
        doc.setSpecialization(rs.getString("specialization"));
        doc.setDepartmentId(rs.getInt("department_id"));
        doc.setDepartmentName(rs.getString("department_name"));
        doc.setLicenseNumber(rs.getString("license_number"));
        doc.setPhone(rs.getString("phone"));
        doc.setEmail(rs.getString("email"));
        doc.setConsultationFee(rs.getBigDecimal("consultation_fee"));
        doc.setAvailable(rs.getBoolean("available"));
        doc.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        return doc;
    }
}
