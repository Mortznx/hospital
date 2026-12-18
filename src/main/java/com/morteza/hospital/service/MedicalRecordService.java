package com.morteza.hospital.service;

import com.morteza.hospital.dto.MedicalRecordDTO;
import com.morteza.hospital.dto.MedicineSelection;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.entity.MedicalRecord;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AppointmentRepository;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.MedicalRecordRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class MedicalRecordService {

    /** برای نوبتی که هنوز تأیید نشده یا لغو شده، پرونده ثبت نمی‌شود. */
    private static final Set<AppointmentStatus> RECORDABLE_STATUSES =
            EnumSet.of(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED);

    private final MedicalRecordRepository medicalRecordRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionService prescriptionService;

    LocalDateTime visitDate = LocalDateTime.now();

    public MedicalRecordService(MedicalRecordRepository medicalRecordRepository,
                                PatientRepository patientRepository,
                                DoctorRepository doctorRepository,
                                AppointmentRepository appointmentRepository,
                                PrescriptionService prescriptionService) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionService = prescriptionService;
    }

    /**
     * ثبت پرونده + (در صورت انتخاب دارو) ساخت نسخه‌ی نهایی‌شده در همان تراکنش.
     * اگر اعتبارسنجی دارویی خطا بدهد، پرونده هم برمی‌گردد.
     */
    @Transactional
    public MedicalRecord createMedicalRecord(MedicalRecordDTO dto, List<MedicineSelection> medicines) {
    if (dto == null) {
        throw new IllegalArgumentException("dto must not be null");
    }
    Patient patient = patientRepository.findById(Ids.require(dto.patientId(), "patientId"))
            .orElseThrow(() -> new ResourceNotFoundException("Patient", dto.patientId()));
    Doctor doctor = doctorRepository.findById(Ids.require(dto.doctorId(), "doctorId"))
            .orElseThrow(() -> new ResourceNotFoundException("Doctor", dto.doctorId()));
    if (!patient.isActive() || !doctor.isActive()) {
        throw new IllegalStateException("patient and doctor must both be active");
    }

    Appointment appointment = null;
    if (dto.appointmentId() != null) {
        appointment = appointmentRepository.findById(dto.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", dto.appointmentId()));
        if (!RECORDABLE_STATUSES.contains(appointment.getStatus())) {
            throw new IllegalStateException(
                    "cannot create a record for an appointment with status " + appointment.getStatus());
        }
        if (medicalRecordRepository.existsByAppointmentId(appointment.getId())) {
            throw new DuplicateResourceException("a medical record already exists for this appointment");
        }
    }

    // تاریخ مراجعه همیشه لحظه‌ی ثبت است (DTO فیلد تاریخ ندارد).
    // سازنده تطابق نوبت با بیمار و پزشک را هم بررسی می‌کند.
    MedicalRecord medicalRecord = new MedicalRecord(
            patient, doctor, appointment, LocalDateTime.now(), dto.symptoms(), dto.medicalHistory());
    if (dto.diagnosis() != null) {
        medicalRecord.updateDiagnosis(dto.diagnosis());
    }
    if (dto.doctorNotes() != null) {
        medicalRecord.updateNotes(dto.doctorNotes());
    }
    final MedicalRecord saved;
    try {
        saved = medicalRecordRepository.save(medicalRecord);
    } catch (DataIntegrityViolationException e) {
        throw new DuplicateResourceException("a medical record already exists for this appointment");
    }
    prescriptionService.createFinalizedWithItems(saved, medicines);

    // ثبت پرونده (و نسخه‌ی همان تراکنش) یعنی بیمار ویزیت شد:
    // نوبتِ همین پرونده خودکار «انجام‌شده» می‌شود تا از فهرست «ویزیت نشده‌ها»
    // به «ویزیت شده‌ها» برود و در پایان شیفت «عدم مراجعه» برایش ثبت نشود.
    if (appointment != null && appointment.getStatus() == AppointmentStatus.CONFIRMED) {
        appointment.complete();
    }
    return saved;
}
    public MedicalRecord getMedicalRecordById(Long id) {
        return medicalRecordRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("MedicalRecord", id));
    }

    /** جدیدترین مراجعه اول. */
    public List<MedicalRecord> getPatientMedicalHistory(Long patientId) {
        if (!patientRepository.existsById(Ids.require(patientId, "patientId"))) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return newestFirst(medicalRecordRepository.findByPatientId(patientId));
    }

    public List<MedicalRecord> getDoctorMedicalRecords(Long doctorId) {
        if (!doctorRepository.existsById(Ids.require(doctorId, "doctorId"))) {
            throw new ResourceNotFoundException("Doctor", doctorId);
        }
        return newestFirst(medicalRecordRepository.findByDoctorId(doctorId));
    }

    @Transactional
    public MedicalRecord updateDiagnosis(Long id, String diagnosis) {
        MedicalRecord record = getMedicalRecordById(id);
        record.updateDiagnosis(diagnosis);
        return record;
    }

    @Transactional
    public MedicalRecord updateNotes(Long id, String notes) {
        MedicalRecord record = getMedicalRecordById(id);
        record.updateNotes(notes);
        return record;
    }

    @Transactional
    public MedicalRecord updateRecord(Long id, MedicalRecordDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        MedicalRecord medicalRecord = getMedicalRecordById(id);
        medicalRecord.updateSymptoms(dto.symptoms());
        medicalRecord.updateDiagnosis(dto.diagnosis());
        medicalRecord.updateNotes(dto.doctorNotes());
        return medicalRecord;
    }

    // ---------- کمکی ----------

    private static List<MedicalRecord> newestFirst(List<MedicalRecord> records) {
        List<MedicalRecord> sorted = new ArrayList<>(records);
        sorted.sort((a, b) -> b.getVisitDate().compareTo(a.getVisitDate()));   // جدیدترین اول
        return sorted;
    }
}