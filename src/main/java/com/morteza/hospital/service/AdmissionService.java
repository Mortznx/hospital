package com.morteza.hospital.service;

import com.morteza.hospital.dto.AdmissionDTO;
import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.BedRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class AdmissionService {

    private final AdmissionRepository admissionRepository;
    private final PatientRepository patientRepository;
    private final BedRepository bedRepository;
    private final InvoiceService invoiceService;
    private final PatientService patientService;
    private final ChargingService chargingService;

    public AdmissionService(AdmissionRepository admissionRepository,
                            PatientRepository patientRepository,
                            BedRepository bedRepository,
                            InvoiceService invoiceService,
                            PatientService patientService,
                            ChargingService chargingService) {
        this.admissionRepository = admissionRepository;
        this.patientRepository = patientRepository;
        this.bedRepository = bedRepository;
        this.invoiceService = invoiceService;
        this.patientService = patientService;
        this.chargingService = chargingService;
    }

    @Transactional
    public Admission admitPatient(AdmissionDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        // قفل بیمار: دو بستری هم‌زمان برای یک بیمار پشت‌سر هم اجرا می‌شوند
        Patient patient = patientRepository.findWithLockById(Ids.require(dto.patientId(), "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", dto.patientId()));
        Bed bed = bedRepository.findById(Ids.require(dto.bedId(), "bedId"))
                .orElseThrow(() -> new ResourceNotFoundException("Bed", dto.bedId()));

        if (admissionRepository.existsByPatientIdAndStatus(patient.getId(), AdmissionStatus.ADMITTED)) {
            throw new IllegalStateException("patient already has an active admission");
        }
        // سازنده: فعال بودن بیمار، علت بستری و bed.occupy() را در همین تراکنش انجام می‌دهد
        Admission admission = new Admission(patient, bed, dto.admissionReason());
        Admission saved = admissionRepository.save(admission);
        // بستری ⇒ مبلغ پایه‌ی بستری با تعرفه‌ی پایه روی صورت‌حسابِ باز بیمار
        chargingService.chargeAdmissionBase(saved);
        return saved;
    }

    public Admission getAdmissionById(Long id) {
        return admissionRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Admission", id));
    }

    public List<Admission> getPatientAdmissions(Long patientId) {
        if (!patientRepository.existsById(Ids.require(patientId, "patientId"))) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return admissionRepository.findByPatientId(patientId);
    }

    public List<Admission> getActiveAdmissions() {
        return admissionRepository.findByStatus(AdmissionStatus.ADMITTED);
    }

    /**
     * ثبت ترخیص و آزادسازی تخت در یک تراکنش (Admission.discharge هر دو را انجام می‌دهد).
     * <p>
     * پایان مراجعه، همان‌جا کامل می‌شود: صورت‌حسابِ <b>تسویه‌شده</b> بسته می‌شود و اگر بیمار
     * نه بستریِ فعال و نه نوبتِ آینده داشته باشد، پرونده‌اش <b>غیرفعال</b> می‌شود تا از
     * «بیماران فعال» بیرون برود. بدون این، ترخیص از صفحه‌ی بستری بیمار را «فعال» باقی می‌گذاشت.
     */
    @Transactional
    public Admission dischargePatient(Long admissionId) {
        Admission admission = getAdmissionById(admissionId);
        admission.discharge(LocalDateTime.now());
        Long patientId = admission.getPatient().getId();
        // آخرین بار، اقامت را با زمان ترخیص حساب کن (ممکن است یک شب اضافه شود)
        chargingService.syncInpatientCharge(admission);
        invoiceService.closePaidInvoicesIfOutOfCare(patientId);
        patientService.deactivateIfOutOfCare(patientId);
        return admission;
    }

    @Transactional
    public Admission transferPatient(Long admissionId, Long newBedId) {
        Admission admission = getAdmissionById(admissionId);
        Long targetId = Ids.require(newBedId, "newBedId");
        if (targetId.equals(admission.getBed().getId())) {
            throw new IllegalArgumentException("patient is already in this bed");
        }
        Bed newBed = bedRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed", targetId));
        admission.changeBed(newBed); // اول تخت جدید اشغال، بعد تخت قبلی آزاد
        return admission;
    }

        /** بستریِ فعالِ یک تخت، در صورت وجود. */
    public Optional<Admission> getActiveAdmissionByBedId(Long bedId) {
        return admissionRepository.findByBedIdAndStatus(Ids.require(bedId, "bedId"),
                                                         AdmissionStatus.ADMITTED);
    }

    /** همه‌ی بستری‌های فعال روی مجموعه‌ای از تخت‌ها (برای صفحه‌ی جزئیات اتاق). */
    public List<Admission> getActiveAdmissionsByBedIds(Collection<Long> bedIds) {
        if (bedIds == null || bedIds.isEmpty()) {
            return List.of();
        }
        return admissionRepository.findByBedIdInAndStatus(bedIds, AdmissionStatus.ADMITTED);
    }
}