package com.morteza.hospital.controller;

import com.morteza.hospital.dto.DoctorDTO;
import com.morteza.hospital.dto.MedicalRecordDTO;
import com.morteza.hospital.entity.MedicalRecord;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.MedicalRecordMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.mapper.PrescriptionMapper;
import com.morteza.hospital.service.DoctorService;
import com.morteza.hospital.service.MedicalRecordService;
import com.morteza.hospital.service.PatientService;
import com.morteza.hospital.service.PrescriptionService;
import com.morteza.hospital.service.WardReportService;
import com.morteza.hospital.dto.RecordListItem;
import com.morteza.hospital.dto.MedicineSelection;
import com.morteza.hospital.dto.MedRowDTO;
import com.morteza.hospital.service.MedicineService;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.security.NurseAccessGuard;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/medical-records")
public class MedicalRecordController {

    /** ثبت پرونده و همه‌ی عملیات نسخه: فقط مدیر و پزشک. */
    private static final String MEDICAL = "hasAnyRole('ADMIN','DOCTOR')";
    /** مشاهده‌ی پرونده‌های پزشکی: مدیر، پذیرش و پزشک. */
    private static final String MEDICAL_CLINICAL = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR','NURSE')";

    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final WardReportService wardReportService;
    private final MedicineService medicineService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final MedicalRecordMapper medicalRecordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final PatientMapper patientMapper;
    private final DoctorMapper doctorMapper;
    private final NurseAccessGuard nurseAccessGuard;

    public MedicalRecordController(MedicalRecordService medicalRecordService,
                                   PrescriptionService prescriptionService,
                                   WardReportService wardReportService,
                                   MedicineService medicineService,
                                   PatientService patientService,
                                   DoctorService doctorService,
                                   MedicalRecordMapper medicalRecordMapper,
                                   PrescriptionMapper prescriptionMapper,
                                   PatientMapper patientMapper,
                                   DoctorMapper doctorMapper,
                                   NurseAccessGuard nurseAccessGuard) {
        this.medicalRecordService = medicalRecordService;
        this.prescriptionService = prescriptionService;
        this.wardReportService = wardReportService;
        this.medicineService = medicineService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.medicalRecordMapper = medicalRecordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.patientMapper = patientMapper;
        this.doctorMapper = doctorMapper;
        this.nurseAccessGuard = nurseAccessGuard;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    @PreAuthorize(MEDICAL_CLINICAL)
    public String listPatientRecords(@RequestParam Long patientId,
                                     @AuthenticationPrincipal CustomUserDetails me,
                                     Model model) {
        // پرستار (فقط خواندن) و فقط برای بیمارانِ خودش
        nurseAccessGuard.assertCanSeePatient(me, patientId);
        model.addAttribute("patient", patientMapper.toDto(patientService.getPatientById(patientId)));
        List<RecordListItem> entries = new ArrayList<>();
        medicalRecordService.getPatientMedicalHistory(patientId).stream()
                .map(medicalRecordMapper::toResponse)
                .forEach(r -> entries.add(
                        RecordListItem.record(r.id(), r.visitDate(), r.doctorName(), r.diagnosis())));
        wardReportService.getByPatient(patientId)
                .forEach(r -> entries.add(
                        RecordListItem.wardReport(r.id(), r.reportDate(), r.authorUsername(), r.symptoms())));
        entries.sort(Comparator.comparing(RecordListItem::date).reversed());
        model.addAttribute("entries", entries);
        return "medical-records/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize(MEDICAL_CLINICAL)
    public String showRecordDetails(@PathVariable Long id,
                                    @AuthenticationPrincipal CustomUserDetails me,
                                    Model model) {
        MedicalRecord medicalRecord = medicalRecordService.getMedicalRecordById(id);
        nurseAccessGuard.assertCanSeePatient(me, medicalRecord.getPatient().getId());
        model.addAttribute("recordForm", medicalRecordMapper.toForm(medicalRecord));
        populateDetails(model, medicalRecord);
        return "medical-records/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(MEDICAL)
    public String showCreateRecordForm(@RequestParam(required = false) Long patientId,
                                       @RequestParam(required = false) Long doctorId,
                                       @RequestParam(required = false) Long appointmentId,
                                       @AuthenticationPrincipal CustomUserDetails me,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        if (patientId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای ثبت پرونده ابتدا بیمار را از فهرست انتخاب کنید.");
            return "redirect:/patients";
        }
        Long effectiveDoctorId = resolveDoctorId(me, doctorId);
        if (isDoctor(me) && effectiveDoctorId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "حساب شما به هیچ پزشکی متصل نیست؛ ابتدا حساب را به پزشک وصل کنید.");
            return "redirect:/appointments";
        }
        model.addAttribute("recordForm",
                new MedicalRecordDTO(patientId, effectiveDoctorId, appointmentId, null, null, null, null));
        model.addAttribute("lockedDoctorName", doctorDisplayName(effectiveDoctorId, me));
        addVisitContext(model, appointmentId);
        populateCreateForm(model, patientId);
        model.addAttribute("medRows", java.util.List.of());
        return "medical-records/form";
    }

    @PostMapping
    @PreAuthorize(MEDICAL)
    public String createRecord(@Valid @ModelAttribute("recordForm") MedicalRecordDTO dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes,
                               @AuthenticationPrincipal CustomUserDetails me,
                               @RequestParam(required = false) List<Long> medicineIds,
                               @RequestParam(required = false) List<String> quantities,
                               @RequestParam(required = false) List<String> notes) {
        List<MedicineSelection> selection = buildMedicines(medicineIds, quantities, notes, result);
        // برای پزشک، پزشکِ پرونده همیشه همان حساب وارد‌شده است (نادیده گرفتن مقدار فرم)
        Long effectiveDoctorId = resolveDoctorId(me, dto.doctorId());
        if (!result.hasErrors() && effectiveDoctorId == null) {
            if (isDoctor(me)) {
                result.reject("record.doctor", "حساب شما به هیچ پزشکی متصل نیست.");
            } else {
                result.rejectValue("doctorId", "record.doctor", "پزشک را انتخاب کنید.");
            }
        }
        MedicalRecordDTO effective = new MedicalRecordDTO(dto.patientId(), effectiveDoctorId,
                dto.appointmentId(), dto.symptoms(), dto.medicalHistory(), dto.diagnosis(), dto.doctorNotes());
        boolean fromAppointment = effective.appointmentId() != null;
        if (!result.hasErrors()) {
            try {
                MedicalRecord saved = medicalRecordService.createMedicalRecord(effective, selection);
                redirectAttributes.addFlashAttribute("successMessage", "پرونده‌ی پزشکی ثبت شد.");
                // نوبت‌محور (ویزیت) → برگشت به فهرست نوبت‌ها؛ وگرنه صفحه‌ی پرونده
                return fromAppointment ? "redirect:/appointments" : "redirect:/medical-records/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                // نوبت نامعتبر یا تکراری، بیمار یا پزشک غیرفعال، ناهماهنگی نوبت با بیمار/پزشک
                result.reject("record.invalid", e.getMessage());
            }
        }
        model.addAttribute("lockedDoctorName", doctorDisplayName(effectiveDoctorId, me));
        addVisitContext(model, effective.appointmentId());
        populateCreateForm(model, effective.patientId());
        model.addAttribute("medRows", buildMedRows(medicineIds, quantities, notes));
        return "medical-records/form";
    }

    /** زیپ کردن ردیف‌های دارو از سه لیست موازی؛ ردیف کاملاً خالی رد می‌شود. */
    private List<MedicineSelection> buildMedicines(List<Long> medicineIds, List<String> quantities,
                                                   List<String> notes, BindingResult result) {
        List<MedicineSelection> out = new ArrayList<>();
        int n = Math.max(medicineIds == null ? 0 : medicineIds.size(),
                 Math.max(quantities == null ? 0 : quantities.size(),
                          notes == null ? 0 : notes.size()));
        for (int i = 0; i < n; i++) {
            Long id = at(medicineIds, i);
            String rawQty = at(quantities, i);
            String rawNotes = at(notes, i);
            String trimmedNotes = rawNotes == null ? "" : rawNotes.trim();
            boolean emptyRow = id == null && (rawQty == null || rawQty.isBlank()) && trimmedNotes.isBlank();
            if (emptyRow) {
                continue;
            }
            String qtyText = rawQty == null ? "" : rawQty.trim();
            int qty;
            if (qtyText.isEmpty()) {
                qty = 10;   // پیش‌فرض
            } else {
                try {
                    qty = Integer.parseInt(qtyText);
                } catch (NumberFormatException e) {
                    result.reject("record.meds", "ردیف " + (i + 1) + ": تعداد دارو نامعتبر است.");
                    continue;
                }
            }
            out.add(new MedicineSelection(id, qty, trimmedNotes));
        }
        return out;
    }

    /** ردیف‌های فرم بعد از خطای اعتبارسنجی بازگردانده می‌شوند تا داده‌ها از بین نرود. */
    private List<MedRowDTO> buildMedRows(List<Long> medicineIds, List<String> quantities, List<String> notes) {
        List<MedRowDTO> rows = new ArrayList<>();
        int n = medicineIds == null ? 0 : medicineIds.size();
        for (int i = 0; i < n; i++) {
            Long id = medicineIds.get(i);
            String name = null;
            if (id != null) {
                try {
                    name = medicineService.getMedicineById(id).getName();
                } catch (RuntimeException ignored) {
                    name = null;
                }
            }
            rows.add(new MedRowDTO(id, name,
                    quantities == null || i >= quantities.size() ? "" : quantities.get(i),
                    notes == null || i >= notes.size() ? "" : notes.get(i)));
        }
        return rows;
    }

    private static <T> T at(List<T> list, int i) {
        return list == null || i >= list.size() ? null : list.get(i);
    }

    // ---------- ویرایش (فرم در صفحه‌ی جزئیات)؛ فقط مدیر و پزشک ----------

    @PostMapping("/{id}")
    @PreAuthorize(MEDICAL)
    public String updateRecord(@PathVariable Long id,
                               @Valid @ModelAttribute("recordForm") MedicalRecordDTO dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                medicalRecordService.updateRecord(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "پرونده به‌روزرسانی شد.");
                return "redirect:/medical-records/" + id;
            } catch (IllegalArgumentException | IllegalStateException e) {
                result.reject("record.invalid", e.getMessage());
            }
        }
        populateDetails(model, medicalRecordService.getMedicalRecordById(id));
        return "medical-records/details";
    }

    // ---------- کمکی ----------

    private void populateDetails(Model model, MedicalRecord medicalRecord) {
        model.addAttribute("medicalRecord", medicalRecordMapper.toResponse(medicalRecord));
        model.addAttribute("prescriptions",
                prescriptionService.getPrescriptionsByMedicalRecord(medicalRecord.getId()).stream()
                        .map(prescriptionMapper::toResponse)
                        .toList());
    }

    /**
     * اگر فرم از مسیر نوبت باز شده باشد، کل صفحه در کانتکست «نوبت‌ها» رندر می‌شود:
     * تب فعالِ نوار = نوبت‌ها و مقصد دکمه‌ی «انصراف»/بازگشت = فهرست نوبت‌ها.
     * وگرنه همان کانتکست «بیماران» باقی می‌ماند.
     */
    private void addVisitContext(Model model, Long appointmentId) {
        boolean fromAppointment = appointmentId != null;
        model.addAttribute("layoutSection", fromAppointment ? "appointments" : "patients");
        model.addAttribute("backUrl", fromAppointment ? "/appointments" : "/patients");
    }

    private boolean isDoctor(CustomUserDetails me) {
        return me != null && me.getRole() == UserRole.DOCTOR;
    }

    /** برای نقش پزشک همیشه شناسه‌ی پزشکِ لینک‌شده به حساب برمی‌گردد؛ برای مدیر: همان مقدار درخواستی. */
    private Long resolveDoctorId(CustomUserDetails me, Long requested) {
        return isDoctor(me) ? me.getDoctorId() : requested;
    }

    private String doctorDisplayName(Long doctorId, CustomUserDetails me) {
        if (!isDoctor(me) || doctorId == null) {
            return null;
        }
        try {
            var d = doctorService.getDoctorById(doctorId);
            return d.getFirstName() + " " + d.getLastName();
        } catch (RuntimeException e) {
            return me.getUsername();
        }
    }

    private void populateCreateForm(Model model, Long patientId) {
        if (patientId != null) {
            model.addAttribute("selectedPatient",
                    patientMapper.toDto(patientService.getPatientById(patientId)));
        }
        List<DoctorDTO> doctors = doctorService.getActiveDoctors().stream()
                .map(doctorMapper::toDto)
                .toList();
        model.addAttribute("doctors", doctors);
    }
}