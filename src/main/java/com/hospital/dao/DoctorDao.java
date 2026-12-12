package com.hospital.dao;

import com.hospital.model.Doctor;

import java.util.List;
import java.util.Optional;

public interface DoctorDao {
    Doctor create(Doctor doctor);
    Optional<Doctor> findById(int doctorId);
    List<Doctor> findAll();
    List<Doctor> findByDepartment(int departmentId);
    List<Doctor> search(String query);
    boolean update(Doctor doctor);
    boolean delete(int doctorId);
}
