package com.hospital.service;

import com.hospital.dao.DepartmentDao;
import com.hospital.dao.RoomDao;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.model.Department;
import com.hospital.model.Room;
import com.hospital.model.RoomStatus;
import com.hospital.util.ValidationUtils;

import java.util.List;

public class DepartmentService {
    private final DepartmentDao departmentDao;
    private final RoomDao roomDao;

    public DepartmentService(DepartmentDao departmentDao, RoomDao roomDao) {
        this.departmentDao = departmentDao;
        this.roomDao = roomDao;
    }

    public Department createDepartment(Department department) {
        department.setName(ValidationUtils.requireNonBlank(department.getName(), "Department name"));
        return departmentDao.create(department);
    }

    public List<Department> listDepartments() {
        return departmentDao.findAll();
    }

    public Department getDepartment(int departmentId) {
        return departmentDao.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department #" + departmentId + " not found."));
    }

    public Room createRoom(Room room) {
        room.setRoomNumber(ValidationUtils.requireNonBlank(room.getRoomNumber(), "Room number"));
        getDepartment(room.getDepartmentId());
        ValidationUtils.requireNonNegative(room.getDailyRate(), "Daily rate");
        if (room.getRoomType() == null) {
            throw new com.hospital.exception.ValidationException("Room type is required.");
        }
        if (room.getStatus() == null) {
            room.setStatus(RoomStatus.AVAILABLE);
        }
        return roomDao.create(room);
    }

    public List<Room> listRooms() {
        return roomDao.findAll();
    }

    public List<Room> listAvailableRooms() {
        return roomDao.findByStatus(RoomStatus.AVAILABLE);
    }

    public void updateRoomStatus(int roomId, RoomStatus status) {
        roomDao.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room #" + roomId + " not found."));
        roomDao.updateStatus(roomId, status);
    }
}
