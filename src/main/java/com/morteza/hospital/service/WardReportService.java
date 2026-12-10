package com.morteza.hospital.service;

import com.morteza.hospital.dto.WardReportForm;
import com.morteza.hospital.dto.WardReportResponseDTO;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.entity.WardReport;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.WardReportMapper;
import com.morteza.hospital.repository.PatientRepository;
import com.morteza.hospital.repository.UserRepository;
import com.morteza.hospital.repository.WardReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * گزارش‌های بخش روی بیمار. فقط فهرست و افزودن؛
 * هیچ متد ویرایش/حذف عمداً وجود ندارد (مسئول بخش گزارش ثبت می‌کند، نه ویرایش).
 */
@Service
@Transactional(readOnly = true)
public class WardReportService {

    private final WardReportRepository reportRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final WardReportMapper mapper;

    public WardReportService(WardReportRepository reportRepository,
                             PatientRepository patientRepository,
                             UserRepository userRepository,
                             WardReportMapper mapper) {
        this.reportRepository = reportRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    public List<WardReportResponseDTO> getByPatient(Long patientId) {
        if (patientRepository.findById(Ids.require(patientId, "patientId")).isEmpty()) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return reportRepository.findByPatientIdOrderByReportDateDesc(patientId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    public WardReportResponseDTO getById(Long id) {
        return mapper.toResponse(findById(id));
    }

    @Transactional
    public WardReportResponseDTO create(Long patientId, Long authorId, WardReportForm form) {
        if (form == null) {
            throw new IllegalArgumentException("form must not be null");
        }
        Patient patient = patientRepository.findById(Ids.require(patientId, "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));
        User author = userRepository.findById(Ids.require(authorId, "authorId"))
                .orElseThrow(() -> new ResourceNotFoundException("User", authorId));
        WardReport saved = reportRepository.save(
                new WardReport(patient, author, form.symptoms(), form.notes()));
        return mapper.toResponse(saved);
    }

    private WardReport findById(Long id) {
        return reportRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("WardReport", id));
    }
}
