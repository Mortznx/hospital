package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.BedDTO;
import com.morteza.hospital.entity.Bed;
import org.springframework.stereotype.Component;

@Component
public class BedMapper {

    public BedDTO toDto(Bed b) {
        return new BedDTO(b.getId(), b.getBedNumber(),
                b.getRoom().getId(), b.getRoom().getRoomNumber(), b.getStatus());
    }
}