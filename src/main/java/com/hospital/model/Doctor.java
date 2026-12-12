package com.hospital.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Doctor {
    private int doctorId;
    private String firstName;
    private String lastName;
    private String specialization;
    private int departmentId;
    private String departmentName;
    private String licenseNumber;
    private String phone;
    private String email;
    private BigDecimal consultationFee;
    private boolean available;
    private LocalDateTime createdAt;

    public Doctor() {}

    public Doctor(int doctorId, String firstName, String lastName, String specialization,
                  int departmentId, String licenseNumber, String phone, String email,
                  BigDecimal consultationFee, boolean available) {
        this.doctorId = doctorId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.specialization = specialization;
        this.departmentId = departmentId;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.email = email;
        this.consultationFee = consultationFee;
        this.available = available;
    }

    public String getFullName() {
        return "Dr. " + firstName + " " + lastName;
    }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return getFullName() + " - " + specialization + " (#" + doctorId + ")";
    }
}
