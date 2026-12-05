package com.morteza.hospital.controller;

import com.morteza.hospital.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.function.BiFunction;

@Controller
@RequestMapping("/reports")
public class ReportController {

    /** گزارش‌ها (به‌ویژه مالی) فقط برای مدیر و حسابدار. */
    private static final String REPORTS = "hasAnyRole('ADMIN','ACCOUNTANT')";

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    @PreAuthorize(REPORTS)
    public String showReportsPage(Model model) {
        model.addAttribute("startDate", firstDayOfMonth());
        model.addAttribute("endDate", LocalDate.now());
        return "reports/index";
    }

    @GetMapping("/revenue")
    @PreAuthorize(REPORTS)
    public String showRevenueReport(@RequestParam(required = false) LocalDate startDate,
                                    @RequestParam(required = false) LocalDate endDate,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        return renderReport(startDate, endDate, "reports/revenue",
                reportService::getRevenueReport, model, redirectAttributes);
    }

    @GetMapping("/appointments")
    @PreAuthorize(REPORTS)
    public String showAppointmentReport(@RequestParam(required = false) LocalDate startDate,
                                        @RequestParam(required = false) LocalDate endDate,
                                        Model model,
                                        RedirectAttributes redirectAttributes) {
        return renderReport(startDate, endDate, "reports/appointments",
                reportService::getAppointmentReport, model, redirectAttributes);
    }

    @GetMapping("/admissions")
    @PreAuthorize(REPORTS)
    public String showAdmissionReport(@RequestParam(required = false) LocalDate startDate,
                                      @RequestParam(required = false) LocalDate endDate,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        return renderReport(startDate, endDate, "reports/admissions",
                reportService::getAdmissionReport, model, redirectAttributes);
    }

    // ---------- کمکی ----------

    /** الگوی مشترک: پیش‌فرض بازه، تولید گزارش، و بازگشت به صفحه‌ی گزارش‌ها در خطای بازه (DRY). */
    private String renderReport(LocalDate startDate, LocalDate endDate, String view,
                                BiFunction<LocalDate, LocalDate, Object> generator,
                                Model model, RedirectAttributes redirectAttributes) {
        LocalDate start = (startDate != null) ? startDate : firstDayOfMonth();
        LocalDate end = (endDate != null) ? endDate : LocalDate.now();
        try {
            model.addAttribute("report", generator.apply(start, end));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/reports";
        }
        model.addAttribute("startDate", start);
        model.addAttribute("endDate", end);
        return view;
    }

    private LocalDate firstDayOfMonth() {
        return LocalDate.now().withDayOfMonth(1);
    }
}