package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.BedDTO;
import com.morteza.hospital.entity.Bed;
import org.springframework.stereotype.Component;

@Component
public class BedMapper {

    public BedDTO toDto(Bed b) {
        var room = b.getRoom();
        var department = (room != null) ? room.getDepartment() : null;
        return new BedDTO(b.getId(), b.getBedNumber(), room.getId(), room.getRoomNumber(),
                (department != null) ? department.getId() : null,
                (department != null) ? department.getName() : null,
                b.getStatus());
    }
}