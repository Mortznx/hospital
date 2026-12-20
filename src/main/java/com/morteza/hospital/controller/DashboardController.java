package com.morteza.hospital.controller;

import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.DashboardService;
import com.morteza.hospital.service.DepartmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;
    private final DepartmentService departmentService;

    public DashboardController(DashboardService dashboardService,
                               DepartmentService departmentService) {
        this.dashboardService = dashboardService;
        this.departmentService = departmentService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String showDashboard(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        if (me.getRole() == UserRole.PHARMACY) {
            return "redirect:/pharmacy/prescriptions";   // داروخانه فقط بخش خودش را می‌بیند
        }
        if (me.getRole() == UserRole.NURSE) {
            return "redirect:/patients";   // پرستار فقط به صفحه‌ی بیمارانِ خودش دسترسی دارد
        }
        if (me.getRole() == UserRole.WAREHOUSE) {
            return "redirect:/warehouse/requests";   // انباردار فقط بخش انبار را می‌بیند
        }
        Long scopeDepartmentId = scopeDepartmentId(me);
        if (scopeDepartmentId != null) {
            model.addAttribute("stats", dashboardService.getDepartmentStatistics(scopeDepartmentId));
            model.addAttribute("scopeDepartmentName",
                    departmentService.getDepartmentById(scopeDepartmentId).getName());
        } else {
            model.addAttribute("stats", dashboardService.getDashboardStatistics());
        }
        // پنل ظرفیت تخت‌ها: برای پذیرشِ متصل به بخش فقط همان بخش، وگرنه همه‌ی بخش‌های فعال
        model.addAttribute("bedPanels", dashboardService.getBedOccupancy(scopeDepartmentId));
        return "dashboard/index";
    }

    /** حساب پذیرش متصل به بخش → شناسه‌ی همان بخش؛ در غیر این صورت null (نمایش همه). */
    private static Long scopeDepartmentId(CustomUserDetails me) {
        if (me == null || me.getRole() != UserRole.RECEPTIONIST) {
            return null;
        }
        return me.getDepartmentId();
    }
}
