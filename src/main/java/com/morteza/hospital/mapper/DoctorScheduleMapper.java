package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.DoctorScheduleResponseDTO;
import com.morteza.hospital.entity.DoctorSchedule;
import org.springframework.stereotype.Component;

@Component
public class DoctorScheduleMapper {

    public DoctorScheduleResponseDTO toResponse(DoctorSchedule s) {
        return new DoctorScheduleResponseDTO(s.getId(), s.getDayOfWeek(), s.getStartTime(),
                s.getEndTime(), s.getValidFrom(), s.getValidUntil(), s.isActive());
    }
}