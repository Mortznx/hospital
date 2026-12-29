package com.morteza.hospital.dto;

import java.util.List;


public record KardexView(PatientDTO patient, List<KardexEntry> entries) {

    public boolean isEmpty() {
        return entries == null || entries.isEmpty();
    }
}
