package com.morteza.hospital.service;

import com.morteza.hospital.entity.Department;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.DepartmentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public Department createDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("department must not be null");
        }
        if (departmentRepository.existsByName(department.getName())) {
            throw new DuplicateResourceException("a department with this name already exists");
        }
        try {
            return departmentRepository.save(department);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a department with this name already exists");
        }
    }

    @Transactional
    public Department updateDepartment(Long id, Department department) {
        if (department == null) {
            throw new IllegalArgumentException("department must not be null");
        }
        Department existing = getDepartmentById(id);
        String newName = department.getName();
        if (!existing.getName().equals(newName) && departmentRepository.existsByName(newName)) {
            throw new DuplicateResourceException("a department with this name already exists");
        }
        existing.updateDepartmentInfo(newName, department.getDescription(), department.getPhoneNumber());
        try {
            // flush داخل try: تا تعارض هم‌زمان نام همین‌جا گرفته شود، نه موقع commit
            return departmentRepository.saveAndFlush(existing);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a department with this name already exists");
        }
    }

    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @Transactional
    public void deactivateDepartment(Long id) {
        getDepartmentById(id).deactivate();
    }

    @Transactional
    public void activateDepartment(Long id) {
        getDepartmentById(id).activate();
    }
}