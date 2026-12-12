package com.hospital.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Admission {
    private int admissionId;
    private int patientId;
    private String patientName;
    private int roomId;
    private String roomNumber;
    private BigDecimal roomDailyRate;
    private int attendingDoctorId;
    private String attendingDoctorName;
    private LocalDateTime admittedAt;
    private LocalDateTime dischargedAt;
    private String diagnosis;
    private AdmissionStatus status;
    private String notes;

    public Admission() {}

    public int getAdmissionId() { return admissionId; }
    public void setAdmissionId(int admissionId) { this.admissionId = admissionId; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public BigDecimal getRoomDailyRate() { return roomDailyRate; }
    public void setRoomDailyRate(BigDecimal roomDailyRate) { this.roomDailyRate = roomDailyRate; }

    public int getAttendingDoctorId() { return attendingDoctorId; }
    public void setAttendingDoctorId(int attendingDoctorId) { this.attendingDoctorId = attendingDoctorId; }

    public String getAttendingDoctorName() { return attendingDoctorName; }
    public void setAttendingDoctorName(String attendingDoctorName) { this.attendingDoctorName = attendingDoctorName; }

    public LocalDateTime getAdmittedAt() { return admittedAt; }
    public void setAdmittedAt(LocalDateTime admittedAt) { this.admittedAt = admittedAt; }

    public LocalDateTime getDischargedAt() { return dischargedAt; }
    public void setDischargedAt(LocalDateTime dischargedAt) { this.dischargedAt = dischargedAt; }

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public AdmissionStatus getStatus() { return status; }
    public void setStatus(AdmissionStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
