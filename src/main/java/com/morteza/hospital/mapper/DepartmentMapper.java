package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.DepartmentDTO;
import com.morteza.hospital.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public DepartmentDTO toDto(Department d) {
        return new DepartmentDTO(d.getId(), d.getName(), d.getDescription(),
                d.getPhoneNumber(), d.isActive());
    }

    public Department toEntity(DepartmentDTO dto) {
        return new Department(dto.name(), dto.description(), dto.phoneNumber());
    }
}