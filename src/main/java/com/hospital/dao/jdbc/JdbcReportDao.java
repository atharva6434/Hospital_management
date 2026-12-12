package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.ReportDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.DashboardSummary;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JdbcReportDao implements ReportDao {
    private final ConnectionManager connectionManager;

    public JdbcReportDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public DashboardSummary getDashboardSummary() {
        String sql =
                "SELECT " +
                "(SELECT COUNT(*) FROM patients) AS total_patients, " +
                "(SELECT COUNT(*) FROM doctors) AS total_doctors, " +
                "(SELECT COUNT(*) FROM appointments WHERE status = 'SCHEDULED') AS scheduled_appointments, " +
                "(SELECT COUNT(*) FROM admissions WHERE status = 'ADMITTED') AS active_admissions, " +
                "(SELECT COUNT(*) FROM rooms WHERE status = 'AVAILABLE') AS available_rooms, " +
                "(SELECT COALESCE(SUM(total_amount - paid_amount), 0.00) FROM bills) AS outstanding_revenue, " +
                "(SELECT COALESCE(SUM(paid_amount), 0.00) FROM bills) AS collected_revenue";

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            DashboardSummary summary = new DashboardSummary();
            if (rs.next()) {
                summary.setTotalPatients(rs.getInt("total_patients"));
                summary.setTotalDoctors(rs.getInt("total_doctors"));
                summary.setScheduledAppointments(rs.getInt("scheduled_appointments"));
                summary.setActiveAdmissions(rs.getInt("active_admissions"));
                summary.setAvailableRooms(rs.getInt("available_rooms"));
                BigDecimal outstanding = rs.getBigDecimal("outstanding_revenue");
                BigDecimal collected = rs.getBigDecimal("collected_revenue");
                summary.setOutstandingRevenue(outstanding != null ? outstanding : BigDecimal.ZERO);
                summary.setCollectedRevenue(collected != null ? collected : BigDecimal.ZERO);
            }
            return summary;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch dashboard summary", e);
        }
    }
}
