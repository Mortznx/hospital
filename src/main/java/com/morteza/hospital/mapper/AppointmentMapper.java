package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.AppointmentDTO;
import com.morteza.hospital.entity.Appointment;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

    public AppointmentDTO toDto(Appointment a) {
        return new AppointmentDTO(
                a.getId(), a.getPatient().getFullName(), a.getDoctor().getFullName(),
                a.getAppointmentDateTime(), a.getStatus(),
                a.getPatient().getId(), a.getDoctor().getId(),
                a.getReason(), a.getCancellationReason(), a.getCreatedAt());
    }
}