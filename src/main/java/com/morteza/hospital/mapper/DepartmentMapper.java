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

    /** برای ثبت و ویرایش؛ سازنده‌ی Entity نام را اعتبارسنجی می‌کند. */
    public Department toEntity(DepartmentDTO dto) {
        return new Department(dto.name(), dto.description(), dto.phoneNumber());
    }
}