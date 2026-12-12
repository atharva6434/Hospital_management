package com.hospital.dao;

import com.hospital.model.Room;
import com.hospital.model.RoomStatus;

import java.util.List;
import java.util.Optional;

public interface RoomDao {
    Room create(Room room);
    Optional<Room> findById(int roomId);
    List<Room> findAll();
    List<Room> findByStatus(RoomStatus status);
    boolean updateStatus(int roomId, RoomStatus status);
    boolean update(Room room);
}
