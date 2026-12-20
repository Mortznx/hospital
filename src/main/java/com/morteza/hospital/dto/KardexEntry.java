package com.morteza.hospital.dto;

import java.time.LocalDateTime;
import java.util.List;


public record KardexEntry(
        Kind kind,
        Long id,
        LocalDateTime date,
        String authorLabel,
        String symptoms,
        String medicalHistory,
        String diagnosis,
        String notes,
        List<PrescriptionItemResponseDTO> medicines) {

    public enum Kind {
        MEDICAL_RECORD,
        WARD_REPORT
    }

    /** پرونده/دستور پزشک + داروهای همان پرونده. */
    public static KardexEntry ofRecord(MedicalRecordResponseDTO record,
                                       List<PrescriptionResponseDTO> prescriptions) {
        List<PrescriptionItemResponseDTO> medicines = prescriptions.stream()
                .flatMap(p -> p.items().stream())
                .toList();
        return new KardexEntry(Kind.MEDICAL_RECORD, record.id(), record.visitDate(),
                record.doctorName(), record.symptoms(), record.medicalHistory(),
                record.diagnosis(), record.doctorNotes(), medicines);
    }

    /** گزارش بخش. */
    public static KardexEntry ofWardReport(WardReportResponseDTO report) {
        return new KardexEntry(Kind.WARD_REPORT, report.id(), report.reportDate(),
                report.authorUsername(), report.symptoms(), null, null, report.notes(), List.of());
    }

    public boolean hasMedicines() {
        return medicines != null && !medicines.isEmpty();
    }
}
