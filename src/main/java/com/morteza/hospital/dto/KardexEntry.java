package com.morteza.hospital.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * یک ردیف از «کارتکس بالینی» بیمار برای صفحه‌ی کاردکس پرستاری.
 * <p>
 * دو نوع ردیف داریم و هر دو با یک شکل نمایش داده می‌شوند:
 * <ul>
 *   <li>{@link Kind#MEDICAL_RECORD} — پرونده/دستور پزشک: علائم، سابقه، تشخیص، توضیحات و داروهای تجویزی</li>
 *   <li>{@link Kind#WARD_REPORT} — گزارش بخش: علائم و توضیحات</li>
 * </ul>
 * همه‌ی مقادیر فقط خواندنی هستند؛ این DTO برای نمایش است نه ویرایش.
 */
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
