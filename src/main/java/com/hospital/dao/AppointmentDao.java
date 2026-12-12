package com.hospital.dao;

import com.hospital.model.Appointment;
import com.hospital.model.AppointmentStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentDao {
    Appointment create(Appointment appointment);
    Optional<Appointment> findById(int appointmentId);
    List<Appointment> findAll();
    List<Appointment> findByPatient(int patientId);
    List<Appointment> findByDoctor(int doctorId);
    boolean existsConflict(int doctorId, LocalDateTime windowStart, LocalDateTime windowEnd);
    boolean updateStatus(int appointmentId, AppointmentStatus status, String notes);
    boolean delete(int appointmentId);
}
