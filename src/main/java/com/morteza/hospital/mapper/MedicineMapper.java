package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.MedicineDTO;
import com.morteza.hospital.entity.Medicine;
import org.springframework.stereotype.Component;

@Component
public class MedicineMapper {

    public MedicineDTO toDto(Medicine m) {
        return new MedicineDTO(m.getId(), m.getName(), m.getDescription(), m.getUnit(),
                m.getManufactureYear(), m.getStockQuantity(), m.getMedicineType(),
                m.getPrice(), m.isActive());
    }

    /** For create and update; the entity constructor validates name and unit. */
    public Medicine toEntity(MedicineDTO dto) {
        return new Medicine(dto.name(), dto.description(), dto.unit(),
                dto.manufactureYear(), dto.stockQuantity(), dto.medicineType(), dto.price());
    }
}