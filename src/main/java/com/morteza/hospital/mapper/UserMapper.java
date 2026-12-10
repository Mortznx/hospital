package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.UserDTO;
import com.morteza.hospital.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserDTO toDto(User u) {
        boolean isDoctor = u.getDoctorProfile() != null;
        return new UserDTO(u.getId(), u.getUsername(), u.getRole(), u.isEnabled(), u.getCreatedAt(),
                isDoctor ? u.getDoctorProfile().getId() : null,
                isDoctor ? u.getDoctorProfile().getFullName() : null,
                u.getDepartment() != null ? u.getDepartment().getId() : null,
                u.getDepartment() != null ? u.getDepartment().getName() : null);
    }
}