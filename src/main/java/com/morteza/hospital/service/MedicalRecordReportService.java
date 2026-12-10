package com.morteza.hospital.service;

import com.morteza.hospital.dto.MedicalRecordReportForm;
import com.morteza.hospital.dto.MedicalRecordReportResponseDTO;
import com.morteza.hospital.entity.MedicalRecord;
import com.morteza.hospital.entity.MedicalRecordReport;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.MedicalRecordReportMapper;
import com.morteza.hospital.repository.MedicalRecordReportRepository;
import com.morteza.hospital.repository.MedicalRecordRepository;
import com.morteza.hospital.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * گزارش‌های «بخش» روی پرونده. فقط فهرست و افزودن؛
 * هیچ متد ویرایش/حذف عمداً وجود ندارد.
 */
@Service
@Transactional(readOnly = true)
public class MedicalRecordReportService {

    private final MedicalRecordReportRepository reportRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;
    private final MedicalRecordReportMapper mapper;

    public MedicalRecordReportService(MedicalRecordReportRepository reportRepository,
                                      MedicalRecordRepository medicalRecordRepository,
                                      UserRepository userRepository,
                                      MedicalRecordReportMapper mapper) {
        this.reportRepository = reportRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    public List<MedicalRecordReportResponseDTO> getForRecord(Long recordId) {
        if (medicalRecordRepository.findById(Ids.require(recordId, "recordId")).isEmpty()) {
            throw new ResourceNotFoundException("MedicalRecord", recordId);
        }
        return reportRepository.findByMedicalRecordIdOrderByCreatedAtDesc(recordId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public MedicalRecordReportResponseDTO addReport(Long recordId, Long authorId, MedicalRecordReportForm form) {
        if (form == null) {
            throw new IllegalArgumentException("form must not be null");
        }
        MedicalRecord record = medicalRecordRepository.findById(Ids.require(recordId, "recordId"))
                .orElseThrow(() -> new ResourceNotFoundException("MedicalRecord", recordId));
        User author = userRepository.findById(Ids.require(authorId, "authorId"))
                .orElseThrow(() -> new ResourceNotFoundException("User", authorId));
        MedicalRecordReport saved = reportRepository.save(
                new MedicalRecordReport(record, author, form.symptoms(), form.notes()));
        return mapper.toResponse(saved);
    }
}