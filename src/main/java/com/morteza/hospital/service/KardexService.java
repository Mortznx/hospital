package com.morteza.hospital.service;

import com.morteza.hospital.dto.KardexEntry;
import com.morteza.hospital.dto.KardexView;
import com.morteza.hospital.dto.MedicalRecordResponseDTO;
import com.morteza.hospital.mapper.MedicalRecordMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.mapper.PrescriptionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ساخت «کاردکس پرستاری» بیمار: اطلاعات شخصی + همه‌ی پرونده‌ها و گزارش‌های بخش
 * (هر دو فقط خواندنی، جدیدترین اول).
 * <p>
 * داده‌ی خام از سرویس‌های موجود گرفته می‌شود تا منطق پرونده/نسخه/گزارش تکرار نشود.
 */
@Service
@Transactional(readOnly = true)
public class KardexService {

    private final PatientService patientService;
    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final WardReportService wardReportService;
    private final PatientMapper patientMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final PrescriptionMapper prescriptionMapper;

    public KardexService(PatientService patientService,
                         MedicalRecordService medicalRecordService,
                         PrescriptionService prescriptionService,
                         WardReportService wardReportService,
                         PatientMapper patientMapper,
                         MedicalRecordMapper medicalRecordMapper,
                         PrescriptionMapper prescriptionMapper) {
        this.patientService = patientService;
        this.medicalRecordService = medicalRecordService;
        this.prescriptionService = prescriptionService;
        this.wardReportService = wardReportService;
        this.patientMapper = patientMapper;
        this.medicalRecordMapper = medicalRecordMapper;
        this.prescriptionMapper = prescriptionMapper;
    }

    /** کاردکس کامل یک بیمار؛ اگر پرونده/گزارشی نباشد فهرست خالی برمی‌گردد. */
    public KardexView build(Long patientId) {
        var patient = patientMapper.toDto(patientService.getPatientById(patientId));

        List<KardexEntry> entries = new ArrayList<>();
        for (MedicalRecordResponseDTO record : medicalRecordService.getPatientMedicalHistory(patientId)
                .stream().map(medicalRecordMapper::toResponse).toList()) {
            var prescriptions = prescriptionService.getPrescriptionsByMedicalRecord(record.id())
                    .stream().map(prescriptionMapper::toResponse).toList();
            entries.add(KardexEntry.ofRecord(record, prescriptions));
        }
        wardReportService.getByPatient(patientId).forEach(r -> entries.add(KardexEntry.ofWardReport(r)));

        entries.sort(Comparator.comparing(KardexEntry::date,
                Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        return new KardexView(patient, List.copyOf(entries));
    }
}
