package com.hospital.model;

import java.math.BigDecimal;

public class Room {
    private int roomId;
    private String roomNumber;
    private int departmentId;
    private String departmentName;
    private RoomType roomType;
    private BigDecimal dailyRate;
    private RoomStatus status;

    public Room() {}

    public Room(int roomId, String roomNumber, int departmentId, RoomType roomType,
                BigDecimal dailyRate, RoomStatus status) {
        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.departmentId = departmentId;
        this.roomType = roomType;
        this.dailyRate = dailyRate;
        this.status = status;
    }

    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public RoomType getRoomType() { return roomType; }
    public void setRoomType(RoomType roomType) { this.roomType = roomType; }

    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }

    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }

    @Override
    public String toString() {
        return roomNumber + " [" + roomType + ", " + status + "] - " + dailyRate + "/day";
    }
}
