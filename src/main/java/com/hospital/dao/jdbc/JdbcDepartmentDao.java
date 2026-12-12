package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.DepartmentDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Department;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDepartmentDao implements DepartmentDao {
    private final ConnectionManager connectionManager;

    public JdbcDepartmentDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Department create(Department department) {
        String sql = "INSERT INTO departments (name, description, floor_number, phone_ext) VALUES (?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, department.getName());
            ps.setString(2, department.getDescription());
            ps.setInt(3, department.getFloorNumber());
            ps.setString(4, department.getPhoneExt());
            ps.executeUpdate();
            department.setDepartmentId(JdbcHelper.extractGeneratedId(ps, "Department"));
            return department;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create department: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Department> findById(int departmentId) {
        String sql = "SELECT department_id, name, description, floor_number, phone_ext, created_at FROM departments WHERE department_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch department #" + departmentId, e);
        }
    }

    @Override
    public List<Department> findAll() {
        String sql = "SELECT department_id, name, description, floor_number, phone_ext, created_at FROM departments ORDER BY name";
        List<Department> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list departments", e);
        }
    }

    @Override
    public boolean update(Department department) {
        String sql = "UPDATE departments SET name = ?, description = ?, floor_number = ?, phone_ext = ? WHERE department_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, department.getName());
            ps.setString(2, department.getDescription());
            ps.setInt(3, department.getFloorNumber());
            ps.setString(4, department.getPhoneExt());
            ps.setInt(5, department.getDepartmentId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update department #" + department.getDepartmentId(), e);
        }
    }

    @Override
    public boolean delete(int departmentId) {
        String sql = "DELETE FROM departments WHERE department_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete department #" + departmentId + ": " + e.getMessage(), e);
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setDepartmentId(rs.getInt("department_id"));
        d.setName(rs.getString("name"));
        d.setDescription(rs.getString("description"));
        d.setFloorNumber(rs.getInt("floor_number"));
        d.setPhoneExt(rs.getString("phone_ext"));
        d.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        return d;
    }
}
