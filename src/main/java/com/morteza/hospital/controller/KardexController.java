package com.morteza.hospital.controller;

import com.morteza.hospital.dto.MedicalRecordDTO;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.entity.Nurse;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.security.NurseAccessGuard;
import com.morteza.hospital.service.DoctorService;
import com.morteza.hospital.service.EquipmentRequestService;
import com.morteza.hospital.service.KardexService;
import com.morteza.hospital.service.MedicalRecordService;
import com.morteza.hospital.service.NurseService;
import com.morteza.hospital.service.PatientService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * «کاردکس پرستاری» — صفحه‌ای که جای صفحه‌ی جزئیات بیمار را برای حساب پرستار می‌گیرد.
 * <p>
 * محتوا: اطلاعات شخصی بیمار + کل پرونده‌ها و گزارش‌های بخش به شکل <b>فقط خواندنی</b>
 * (علائم، سابقه، تشخیص، توضیحات پزشک و داروهای تجویزی) و دو عملیات در بالای صفحه:
 * <ol>
 *   <li>افزودن دستور پزشک (با انتخاب پزشک از پزشکانِ بخشِ خودِ پرستار) — در همان
 *       {@code medical_records} به نام آن پزشک ثبت می‌شود و دارو ندارد.</li>
 *   <li>درخواست تجهیزات — با جست‌وجوی تجهیزات و تعیین تعداد؛ در شیء
 *       {@link EquipmentRequest} ذخیره می‌شود.</li>
 * </ol>
 * دسترسی: فقط نقش {@code NURSE} و فقط برای بیمارانی که پرستار مسئول بستری‌شان است.
 */
@Controller
@PreAuthorize("hasRole('NURSE')")
public class KardexController {

    private final KardexService kardexService;
    private final PatientService patientService;
    private final PatientMapper patientMapper;
    private final NurseService nurseService;
    private final NurseAccessGuard nurseAccessGuard;
    private final DoctorService doctorService;
    private final MedicalRecordService medicalRecordService;
    private final EquipmentRequestService equipmentRequestService;

    public KardexController(KardexService kardexService,
                            PatientService patientService,
                            PatientMapper patientMapper,
                            NurseService nurseService,
                            NurseAccessGuard nurseAccessGuard,
                            DoctorService doctorService,
                            MedicalRecordService medicalRecordService,
                            EquipmentRequestService equipmentRequestService) {
        this.kardexService = kardexService;
        this.patientService = patientService;
        this.patientMapper = patientMapper;
        this.nurseService = nurseService;
        this.nurseAccessGuard = nurseAccessGuard;
        this.doctorService = doctorService;
        this.medicalRecordService = medicalRecordService;
        this.equipmentRequestService = equipmentRequestService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- کاردکس ----------

    @GetMapping("/patients/{id}/kardex")
    public String showKardex(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails me,
                             Model model) {
        nurseAccessGuard.assertCanSeePatient(me, id);
        model.addAttribute("kardex", kardexService.build(id));
        model.addAttribute("nurseName", nurseDisplayName(me));
        return "kardex/index";
    }

    // ---------- افزودن دستور پزشک ----------

    @GetMapping("/patients/{id}/kardex/doctor-order")
    public String showDoctorOrderForm(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails me,
                                      Model model) {
        nurseAccessGuard.assertCanSeePatient(me, id);
        model.addAttribute("recordForm", new MedicalRecordDTO(id, null, null, null, null, null, null));
        populateDoctorOrderModel(model, id, me);
        return "kardex/doctor-order-form";
    }

    @PostMapping("/patients/{id}/kardex/doctor-order")
    public String createDoctorOrder(@PathVariable Long id,
                                    @Valid @ModelAttribute("recordForm") MedicalRecordDTO dto,
                                    BindingResult result,
                                    @AuthenticationPrincipal CustomUserDetails me,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        nurseAccessGuard.assertCanSeePatient(me, id);
        Nurse nurse = nurseService.findByUsername(me.getUsername());
        if (nurse == null || nurse.getDepartment() == null) {
            result.reject("doctorOrder.department", "بخش پرستار مشخص نیست؛ با مدیر سیستم تماس بگیرید.");
        }
        Doctor doctor = null;
        if (dto.doctorId() == null) {
            result.rejectValue("doctorId", "doctorOrder.doctor", "پزشک را انتخاب کنید.");
        } else {
            try {
                doctor = doctorService.getDoctorById(dto.doctorId());
            } catch (RuntimeException e) {
                result.rejectValue("doctorId", "doctorOrder.doctor", "پزشک انتخاب‌شده یافت نشد.");
            }
        }
        // فقط پزشکانِ همان بخشِ پرستار قابل انتخاب‌اند (کنترل سمت سرور، نه فقط فهرست فرم)
        if (doctor != null && nurse != null && nurse.getDepartment() != null
                && (doctor.getDepartment() == null
                    || !nurse.getDepartment().getId().equals(doctor.getDepartment().getId()))) {
            result.rejectValue("doctorId", "doctorOrder.doctor",
                    "این پزشک از بخش شما نیست؛ فقط پزشکانِ بخش خودتان قابل انتخاب‌اند.");
        }
        if (doctor != null && !doctor.isActive()) {
            result.rejectValue("doctorId", "doctorOrder.doctor", "این پزشک غیرفعال است.");
        }

        if (!result.hasErrors() && doctor != null) {
            try {
                MedicalRecordDTO effective = new MedicalRecordDTO(id, doctor.getId(), null,
                        dto.symptoms(), dto.medicalHistory(), dto.diagnosis(), dto.doctorNotes());
                // بدون دارو: دستور پزشک فقط پرونده/یادداشت بالینی است
                medicalRecordService.createMedicalRecord(effective, List.of());
                redirectAttributes.addFlashAttribute("successMessage",
                        "دستور پزشک به نام دکتر " + doctor.getFullName() + " ثبت شد و در کاردکس بیمار دیده می‌شود.");
                return "redirect:/patients/" + id + "/kardex";
            } catch (RuntimeException e) {
                result.reject("doctorOrder.invalid", e.getMessage());
            }
        }
        populateDoctorOrderModel(model, id, me);
        return "kardex/doctor-order-form";
    }

    // ---------- درخواست تجهیزات ----------

    @GetMapping("/patients/{id}/kardex/equipment-request")
    public String showEquipmentRequestForm(@PathVariable Long id,
                                           @AuthenticationPrincipal CustomUserDetails me,
                                           Model model) {
        nurseAccessGuard.assertCanSeePatient(me, id);
        model.addAttribute("selectedPatient", patientMapper.toDto(patientService.getPatientById(id)));
        model.addAttribute("nurseDepartmentName", nurseDepartmentName(me));
        return "kardex/equipment-request-form";
    }

    @PostMapping("/patients/{id}/kardex/equipment-request")
    public String createEquipmentRequest(@PathVariable Long id,
                                         @RequestParam(required = false) List<Long> equipmentIds,
                                         @RequestParam(required = false) List<String> quantities,
                                         @AuthenticationPrincipal CustomUserDetails me,
                                         RedirectAttributes redirectAttributes) {
        nurseAccessGuard.assertCanSeePatient(me, id);
        try {
            EquipmentRequest request = equipmentRequestService.createRequest(id, me.getUsername(),
                    buildLines(equipmentIds, quantities));
            redirectAttributes.addFlashAttribute("successMessage",
                    "درخواست تجهیزات با " + request.getItems().size()
                    + " قلم ثبت شد و برای انبار ارسال می‌شود.");
            return "redirect:/nurse/equipment-requests";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/patients/" + id + "/kardex/equipment-request";
        }
    }

    /** فهرست درخواست‌های تجهیزات ثبت‌شده توسط همین پرستار (فقط خواندن). */
    @GetMapping("/nurse/equipment-requests")
    public String listMyEquipmentRequests(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        Long nurseId = nurseService.nurseIdOf(me.getUsername());
        model.addAttribute("requests", (nurseId == null)
                ? List.of()
                : equipmentRequestService.getRequestsOfNurse(nurseId));
        model.addAttribute("nurseDepartmentName", nurseDepartmentName(me));
        return "kardex/equipment-requests";
    }

    // ---------- کمکی ----------

    private void populateDoctorOrderModel(Model model, Long patientId, CustomUserDetails me) {
        model.addAttribute("selectedPatient", patientMapper.toDto(patientService.getPatientById(patientId)));
        model.addAttribute("doctors", doctorsOfNurseDepartment(me));
        model.addAttribute("nurseDepartmentName", nurseDepartmentName(me));
    }

    /** پزشکانِ فعالِ بخشِ پرستار (فهرست انتخاب پزشک در فرم دستور پزشک). */
    private List<Doctor> doctorsOfNurseDepartment(CustomUserDetails me) {
        Nurse nurse = nurseService.findByUsername(me.getUsername());
        if (nurse == null || nurse.getDepartment() == null) {
            return List.of();
        }
        return doctorService.getDoctorsByDepartment(nurse.getDepartment().getId()).stream()
                .filter(Doctor::isActive)
                .toList();
    }

    private String nurseDepartmentName(CustomUserDetails me) {
        Nurse nurse = nurseService.findByUsername(me.getUsername());
        return (nurse != null && nurse.getDepartment() != null) ? nurse.getDepartment().getName() : null;
    }

    private String nurseDisplayName(CustomUserDetails me) {
        Nurse nurse = nurseService.findByUsername(me.getUsername());
        return (nurse != null) ? nurse.getFullName() : me.getUsername();
    }

    /** زیپ کردن دو لیست موازیِ فرم؛ ردیف‌های بدون تجهیزات رد می‌شوند. */
    private static List<EquipmentRequestService.Line> buildLines(List<Long> equipmentIds,
                                                                 List<String> quantities) {
        List<EquipmentRequestService.Line> lines = new ArrayList<>();
        if (equipmentIds == null) {
            return lines;
        }
        for (int i = 0; i < equipmentIds.size(); i++) {
            Long equipmentId = equipmentIds.get(i);
            if (equipmentId == null) {
                continue;
            }
            int quantity = 1;
            if (quantities != null && i < quantities.size() && quantities.get(i) != null
                    && !quantities.get(i).isBlank()) {
                try {
                    quantity = Integer.parseInt(quantities.get(i).trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("تعداد وارد‌شده معتبر نیست.");
                }
            }
            lines.add(new EquipmentRequestService.Line(equipmentId, quantity));
        }
        return lines;
    }
}
