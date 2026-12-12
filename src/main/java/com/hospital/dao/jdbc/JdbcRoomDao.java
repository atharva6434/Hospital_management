package com.hospital.dao.jdbc;

import com.hospital.config.ConnectionManager;
import com.hospital.dao.RoomDao;
import com.hospital.exception.DataAccessException;
import com.hospital.model.Room;
import com.hospital.model.RoomStatus;
import com.hospital.model.RoomType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRoomDao implements RoomDao {
    private static final String BASE_SELECT =
            "SELECT r.room_id, r.room_number, r.department_id, d.name AS department_name, " +
            "r.room_type, r.daily_rate, r.status " +
            "FROM rooms r JOIN departments d ON r.department_id = d.department_id";

    private final ConnectionManager connectionManager;

    public JdbcRoomDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Room create(Room room) {
        String sql = "INSERT INTO rooms (room_number, department_id, room_type, daily_rate, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, room.getRoomNumber());
            ps.setInt(2, room.getDepartmentId());
            ps.setString(3, room.getRoomType().name());
            ps.setBigDecimal(4, room.getDailyRate());
            ps.setString(5, room.getStatus().name());
            ps.executeUpdate();
            room.setRoomId(JdbcHelper.extractGeneratedId(ps, "Room"));
            return room;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create room: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Room> findById(int roomId) {
        String sql = BASE_SELECT + " WHERE r.room_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find room #" + roomId, e);
        }
    }

    @Override
    public List<Room> findAll() {
        String sql = BASE_SELECT + " ORDER BY r.room_number";
        return queryRooms(sql, null);
    }

    @Override
    public List<Room> findByStatus(RoomStatus status) {
        String sql = BASE_SELECT + " WHERE r.status = ? ORDER BY r.room_number";
        return queryRooms(sql, status.name());
    }

    @Override
    public boolean updateStatus(int roomId, RoomStatus status) {
        String sql = "UPDATE rooms SET status = ? WHERE room_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, roomId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update status for room #" + roomId, e);
        }
    }

    @Override
    public boolean update(Room room) {
        String sql = "UPDATE rooms SET room_number = ?, department_id = ?, room_type = ?, daily_rate = ?, status = ? WHERE room_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getRoomNumber());
            ps.setInt(2, room.getDepartmentId());
            ps.setString(3, room.getRoomType().name());
            ps.setBigDecimal(4, room.getDailyRate());
            ps.setString(5, room.getStatus().name());
            ps.setInt(6, room.getRoomId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update room #" + room.getRoomId(), e);
        }
    }

    private List<Room> queryRooms(String sql, String statusFilter) {
        List<Room> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (statusFilter != null) {
                ps.setString(1, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query rooms", e);
        }
    }

    private Room mapRow(ResultSet rs) throws SQLException {
        Room r = new Room();
        r.setRoomId(rs.getInt("room_id"));
        r.setRoomNumber(rs.getString("room_number"));
        r.setDepartmentId(rs.getInt("department_id"));
        r.setDepartmentName(rs.getString("department_name"));
        r.setRoomType(RoomType.valueOf(rs.getString("room_type")));
        r.setDailyRate(rs.getBigDecimal("daily_rate"));
        r.setStatus(RoomStatus.valueOf(rs.getString("status")));
        return r;
    }
}
