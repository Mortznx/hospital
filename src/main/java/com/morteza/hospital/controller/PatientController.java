package com.morteza.hospital.controller;

import com.morteza.hospital.dto.PatientDTO;
import com.morteza.hospital.dto.PatientRegistrationResult;
import com.morteza.hospital.enums.Gender;
import com.morteza.hospital.enums.MaritalStatus;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.security.NurseAccessGuard;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.KardexService;
import com.morteza.hospital.service.PatientService;
import com.morteza.hospital.enums.UserRole;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/patients")
public class PatientController {

    /** مشاهده برای همه‌ی کاربران واردشده؛ تغییر فقط برای مدیر و منشی. */
    private static final String CAN_MODIFY = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private static final int MAX_PAGE_SIZE = 100;
    private static final List<String> BLOOD_TYPES =
            List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    private final PatientService patientService;
    private final PatientMapper patientMapper;
    private final DepartmentService departmentService;
    private final NurseAccessGuard nurseAccessGuard;
    private final KardexService kardexService;

    public PatientController(PatientService patientService, PatientMapper patientMapper,
                             DepartmentService departmentService, NurseAccessGuard nurseAccessGuard,
                             KardexService kardexService) {
        this.patientService = patientService;
        this.patientMapper = patientMapper;
        this.departmentService = departmentService;
        this.nurseAccessGuard = nurseAccessGuard;
        this.kardexService = kardexService;
    }

    /** رشته‌های خالی فرم (مثل گروه خونی انتخاب‌نشده) به null تبدیل می‌شوند. */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    public String listPatients(@RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               @AuthenticationPrincipal CustomUserDetails me,
                               Model model) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("lastName", "firstName"));
        Long nurseId = nurseAccessGuard.nurseIdOf(me);
        Long scopeDepartmentId = (nurseId != null) ? null : scopeDepartmentId(me);
        Page<PatientDTO> patients;
        if (nurseId != null) {
            // پرستار: فقط بیمارانی که بستریِ فعالشان به او سپرده شده است
            patients = patientService.getNursePatients(nurseId, q, pageable).map(patientMapper::toDto);
            model.addAttribute("nurseScope", true);
        } else if (scopeDepartmentId != null) {
            // حساب پذیرش متصل به بخش: فقط بیماران همان بخش (بستری فعلی + نوبت با پزشکان بخش)
            if (q == null || q.isBlank()) {
                patients = patientService.getWardPatients(scopeDepartmentId, pageable).map(patientMapper::toDto);
            } else {
                patients = patientService.searchWardPatients(scopeDepartmentId, q, pageable).map(patientMapper::toDto);
            }
            model.addAttribute("scopeDepartmentName",
                    departmentService.getDepartmentById(scopeDepartmentId).getName());
        } else if (q == null || q.isBlank()) {
            // مرتب‌سازی ثابت و سقف اندازه‌ی صفحه؛ پارامتر sort از کلاینت پذیرفته نمی‌شود
            patients = patientService.getAllPatients(pageable).map(patientMapper::toDto);
        } else {
            List<PatientDTO> found = patientService.searchPatients(q).stream()
                    .map(patientMapper::toDto)
                    .toList();
            patients = new PageImpl<>(found);   // نتیجه‌ی جست‌وجو در یک صفحه
        }
        model.addAttribute("patientsPage", patients);
        model.addAttribute("q", q);
        return "patients/list";
    }

    @GetMapping("/{id}")
    public String showPatientDetails(@PathVariable Long id,
                                     @AuthenticationPrincipal CustomUserDetails me,
                                     Model model) {
        // پرستار فقط جزئیات بیمارانِ خودش را می‌بیند (سایر نقش‌ها بدون محدودیت)
        nurseAccessGuard.assertCanSeePatient(me, id);
        if (nurseAccessGuard.isNurse(me)) {
            // برای حساب پرستار، «کاردکس پرستاری» جای صفحه‌ی جزئیات بیمار را می‌گیرد
            model.addAttribute("kardex", kardexService.build(id));
            model.addAttribute("nurseName", nurseAccessGuard.nurseNameOf(me));
            return "kardex/index";
        }
        model.addAttribute("patient", patientMapper.toDto(patientService.getPatientById(id)));
        return "patients/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(CAN_MODIFY)
    public String showCreatePatientForm(Model model) {
        model.addAttribute("patient", PatientDTO.empty());
        populateFormModel(model, false, null);
        return "patients/form";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String createPatient(@Valid @ModelAttribute("patient") PatientDTO dto,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                PatientRegistrationResult registration = patientService.registerPatient(dto);
                redirectAttributes.addFlashAttribute("successMessage", registration.reactivated()
                        ? "این کد ملی قبلاً ثبت شده بود؛ پرونده‌ی «" + registration.patient().getFullName()
                          + "» دوباره فعال شد. اطلاعات و سابقه‌ی قبلی حفظ شده است و برای این مراجعه "
                          + "صورت‌حساب تازه باز می‌شود."
                        : "بیمار با موفقیت ثبت شد.");
                return "redirect:/patients/" + registration.patient().getId();
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("patient.invalid", e.getMessage());
            }
        }
        populateFormModel(model, false, null);
        return "patients/form";
    }

    // ---------- ویرایش ----------

    @GetMapping("/{id}/edit")
    @PreAuthorize(CAN_MODIFY)
    public String showEditPatientForm(@PathVariable Long id, Model model) {
        model.addAttribute("patient", patientMapper.toDto(patientService.getPatientById(id)));
        populateFormModel(model, true, id);
        return "patients/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize(CAN_MODIFY)
    public String updatePatient(@PathVariable Long id,
                                @Valid @ModelAttribute("patient") PatientDTO dto,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                patientService.updatePatient(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "اطلاعات بیمار به‌روزرسانی شد.");
                return "redirect:/patients/" + id;
            } catch (IllegalArgumentException e) {
                result.reject("patient.invalid", e.getMessage());
            }
        }
        populateFormModel(model, true, id);
        return "patients/form";
    }

    // ---------- فعال/غیرفعال ----------

    @PostMapping("/{id}/deactivate")
    @PreAuthorize(CAN_MODIFY)
    public String deactivatePatient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            patientService.deactivatePatient(id);
            redirectAttributes.addFlashAttribute("successMessage", "بیمار غیرفعال شد.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/patients/" + id;
    }

    /** اضافه‌ی من: سرویس activatePatient دارد و بدون این مسیر بیمار غیرفعال هرگز فعال نمی‌شد. */
    @PostMapping("/{id}/activate")
    @PreAuthorize(CAN_MODIFY)
    public String activatePatient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        patientService.activatePatient(id);
        redirectAttributes.addFlashAttribute("successMessage", "بیمار فعال شد.");
        return "redirect:/patients/" + id;
    }

    // ---------- کمکی ----------

    private void populateFormModel(Model model, boolean editMode, Long patientId) {
        model.addAttribute("editMode", editMode);
        model.addAttribute("patientId", patientId);
        model.addAttribute("genders", Gender.values());
        model.addAttribute("bloodTypes", BLOOD_TYPES);
        model.addAttribute("maritalStatuses", MaritalStatus.values());
    }


    /** حساب پذیرش متصل به بخش → شناسه‌ی همان بخش؛ در غیر این صورت null (نمایش همه). */
    private static Long scopeDepartmentId(CustomUserDetails me) {
        if (me == null || me.getRole() != UserRole.RECEPTIONIST) {
            return null;
        }
        return me.getDepartmentId();
    }
}
