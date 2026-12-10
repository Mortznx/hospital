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
import com.morteza.hospital.service.MedicalRecordReportService;
import com.morteza.hospital.dto.MedicalRecordReportForm;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.security.CustomUserDetails;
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

import java.util.List;

@Controller
@RequestMapping("/medical-records")
public class MedicalRecordController {

    /** ثبت پرونده، ویرایش و همه‌ی عملیات نسخه: فقط مدیر و پزشک. */
    private static final String MEDICAL = "hasAnyRole('ADMIN','DOCTOR')";
    /** مشاهده‌ی پرونده و ثبت گزارش: مدیر، پذیرش و پزشک. */
    private static final String MEDICAL_CLINICAL = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR')";

    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final MedicalRecordReportService reportService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final MedicalRecordMapper medicalRecordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final PatientMapper patientMapper;
    private final DoctorMapper doctorMapper;

    public MedicalRecordController(MedicalRecordService medicalRecordService,
                                   PrescriptionService prescriptionService,
                                   MedicalRecordReportService reportService,
                                   PatientService patientService,
                                   DoctorService doctorService,
                                   MedicalRecordMapper medicalRecordMapper,
                                   PrescriptionMapper prescriptionMapper,
                                   PatientMapper patientMapper,
                                   DoctorMapper doctorMapper) {
        this.medicalRecordService = medicalRecordService;
        this.prescriptionService = prescriptionService;
        this.reportService = reportService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.medicalRecordMapper = medicalRecordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.patientMapper = patientMapper;
        this.doctorMapper = doctorMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    @PreAuthorize(MEDICAL_CLINICAL)
    public String listPatientRecords(@RequestParam Long patientId, Model model) {
        model.addAttribute("patient", patientMapper.toDto(patientService.getPatientById(patientId)));
        model.addAttribute("records", medicalRecordService.getPatientMedicalHistory(patientId).stream()
                .map(medicalRecordMapper::toResponse)
                .toList());
        return "medical-records/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize(MEDICAL_CLINICAL)
    public String showRecordDetails(@PathVariable Long id, Model model) {
        MedicalRecord medicalRecord = medicalRecordService.getMedicalRecordById(id);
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
        return "medical-records/form";
    }

    @PostMapping
    @PreAuthorize(MEDICAL)
    public String createRecord(@Valid @ModelAttribute("recordForm") MedicalRecordDTO dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes,
                               @AuthenticationPrincipal CustomUserDetails me) {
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
                MedicalRecord saved = medicalRecordService.createMedicalRecord(effective);
                redirectAttributes.addFlashAttribute("successMessage", "پرونده‌ی پزشکی ثبت شد.");
                return fromAppointment ? "redirect:/appointments" : "redirect:/medical-records/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                result.reject("record.invalid", e.getMessage());
            }
        }
        model.addAttribute("lockedDoctorName", doctorDisplayName(effectiveDoctorId, me));
        addVisitContext(model, effective.appointmentId());
        populateCreateForm(model, effective.patientId());
        return "medical-records/form";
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

    // ---------- گزارش‌های بخش (فقط افزودن؛ بدون ویرایش/حذف) ----------

    @PostMapping("/{id}/reports")
    @PreAuthorize(MEDICAL_CLINICAL)
    public String addReport(@PathVariable Long id,
                            @Valid @ModelAttribute("reportForm") MedicalRecordReportForm form,
                            BindingResult result,
                            @AuthenticationPrincipal CustomUserDetails me,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                reportService.addReport(id, me.getId(), form);
                redirectAttributes.addFlashAttribute("successMessage", "گزارش ثبت شد.");
                return "redirect:/medical-records/" + id;
            } catch (IllegalArgumentException | ResourceNotFoundException e) {
                result.reject("report.invalid", e.getMessage());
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
        model.addAttribute("reports", reportService.getForRecord(medicalRecord.getId()));
        if (!model.containsAttribute("reportForm")) {
            model.addAttribute("reportForm", MedicalRecordReportForm.empty());
        }
    }

    private void addVisitContext(Model model, Long appointmentId) {
        boolean fromAppointment = appointmentId != null;
        model.addAttribute("layoutSection", fromAppointment ? "appointments" : "patients");
        model.addAttribute("backUrl", fromAppointment ? "/appointments" : "/patients");
    }

    private boolean isDoctor(CustomUserDetails me) {
        return me != null && me.getRole() == UserRole.DOCTOR;
    }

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