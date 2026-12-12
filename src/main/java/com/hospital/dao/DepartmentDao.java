package com.hospital.dao;

import com.hospital.model.Department;

import java.util.List;
import java.util.Optional;

public interface DepartmentDao {
    Department create(Department department);
    Optional<Department> findById(int departmentId);
    List<Department> findAll();
    boolean update(Department department);
    boolean delete(int departmentId);
}
