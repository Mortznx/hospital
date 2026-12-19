package com.morteza.hospital.controller;

import com.morteza.hospital.dto.WardReportForm;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.service.PatientService;
import com.morteza.hospital.service.WardReportService;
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

import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.security.NurseAccessGuard;

@Controller
@RequestMapping("/ward-reports")
public class WardReportController {

    /** ثبت گزارش: فقط مدیر و مسئول بخش (پذیرش). */
    private static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";
    /** مشاهده: کادر بالینی. */
    private static final String CLINICAL = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR','NURSE')";

    private final WardReportService wardReportService;
    private final PatientService patientService;
    private final PatientMapper patientMapper;
    private final NurseAccessGuard nurseAccessGuard;

    public WardReportController(WardReportService wardReportService,
                                PatientService patientService,
                                PatientMapper patientMapper,
                                NurseAccessGuard nurseAccessGuard) {
        this.wardReportService = wardReportService;
        this.patientService = patientService;
        this.patientMapper = patientMapper;
        this.nurseAccessGuard = nurseAccessGuard;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- ثبت گزارش ----------

    @GetMapping("/new")
    @PreAuthorize(FRONT_DESK)
    public String showForm(@RequestParam(required = false) Long patientId,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (patientId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای ثبت گزارش ابتدا بیمار را از فهرست انتخاب کنید.");
            return "redirect:/patients";
        }
        model.addAttribute("selectedPatient",
                patientMapper.toDto(patientService.getPatientById(patientId)));
        model.addAttribute("form", WardReportForm.empty(patientId));
        return "ward-reports/form";
    }

    @PostMapping
    @PreAuthorize(FRONT_DESK)
    public String create(@Valid @ModelAttribute("form") WardReportForm form,
                         BindingResult result,
                         @AuthenticationPrincipal CustomUserDetails me,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                wardReportService.create(form.patientId(), me.getId(), form);
                redirectAttributes.addFlashAttribute("successMessage", "گزارش ثبت شد.");
                return "redirect:/medical-records?patientId=" + form.patientId();
            } catch (IllegalArgumentException | ResourceNotFoundException e) {
                result.reject("wardReport.invalid", e.getMessage());
            }
        }
        model.addAttribute("selectedPatient",
                patientMapper.toDto(patientService.getPatientById(form.patientId())));
        return "ward-reports/form";
    }

    // ---------- مشاهده ----------

    @GetMapping("/{id}")
    @PreAuthorize(CLINICAL)
    public String showDetails(@PathVariable Long id,
                              @AuthenticationPrincipal CustomUserDetails me,
                              Model model) {
        var report = wardReportService.getById(id);
        // پرستار: گزارش‌های بخش را می‌خواند، ولی فقط برای بیمارانِ خودش
        nurseAccessGuard.assertCanSeePatient(me, report.patientId());
        model.addAttribute("report", report);
        return "ward-reports/details";
    }
}
