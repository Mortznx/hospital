package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.RoomDTO;
import com.morteza.hospital.entity.Room;
import org.springframework.stereotype.Component;

@Component
public class RoomMapper {
    public RoomDTO toDto(Room r) {
        return new RoomDTO(r.getId(), r.getRoomNumber(), r.getDepartment().getId(),
                r.getFloor(), r.getRoomType(), r.getDepartment().getName());
    }
}