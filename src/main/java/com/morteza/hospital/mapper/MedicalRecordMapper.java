package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.MedicalRecordDTO;
import com.morteza.hospital.dto.MedicalRecordResponseDTO;
import com.morteza.hospital.entity.MedicalRecord;
import org.springframework.stereotype.Component;

@Component
public class MedicalRecordMapper {

    public MedicalRecordResponseDTO toResponse(MedicalRecord r) {
        return new MedicalRecordResponseDTO(
                r.getId(),
                r.getPatient().getId(), r.getPatient().getFullName(),
                r.getDoctor().getId(), r.getDoctor().getFullName(),
                appointmentId(r), r.getVisitDate(),
                r.getSymptoms(), r.getMedicalHistory(), r.getDiagnosis(), r.getDoctorNotes());
    }

    /** برای پر کردن فرم ویرایش. */
    public MedicalRecordDTO toForm(MedicalRecord r) {
        return new MedicalRecordDTO(
                r.getPatient().getId(), r.getDoctor().getId(), appointmentId(r),
                r.getSymptoms(), r.getMedicalHistory(), r.getDiagnosis(), r.getDoctorNotes());
    }

    private Long appointmentId(MedicalRecord r) {
        return r.getAppointment() != null ? r.getAppointment().getId() : null;
    }
}