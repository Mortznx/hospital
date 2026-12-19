package com.morteza.hospital.controller;

import com.morteza.hospital.dto.NurseDTO;
import com.morteza.hospital.entity.Nurse;
import com.morteza.hospital.enums.NurseShift;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.NurseService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * مدیریت پرستارها — فقط مدیر سیستم.
 * <p>
 * پرستار «کاربر» هم هست: هنگام ساخت، حساب کاربری با نقش {@code NURSE} و پروفایل پرستار
 * (کد ملی، بخش، شماره نظام پرستاری، شیفت، تلفن) با هم ساخته می‌شوند؛ به همین دلیل
 * این صفحه از صفحه‌ی کاربران (دکمه‌ی «پرستار جدید») باز می‌شود.
 */
@Controller
@RequestMapping("/nurses")
@PreAuthorize("hasRole('ADMIN')")
public class NurseController {

    private final NurseService nurseService;
    private final DepartmentService departmentService;

    public NurseController(NurseService nurseService, DepartmentService departmentService) {
        this.nurseService = nurseService;
        this.departmentService = departmentService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        // رشته‌های خالی (مثل رمز در فرم ویرایش) به null تبدیل می‌شوند
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست ----------

    @GetMapping
    public String listNurses(Model model) {
        model.addAttribute("nurses", nurseService.getAllNurses().stream().map(NurseController::toDto).toList());
        return "nurses/list";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("nurse", new NurseDTO(null, null, null, null, null, null, null, null,
                null, NurseShift.MORNING, true, null));
        populateFormModel(model, false, null);
        return "nurses/form";
    }

    @PostMapping
    public String createNurse(@Valid @ModelAttribute("nurse") NurseDTO dto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Nurse nurse = nurseService.createNurse(dto);
                redirectAttributes.addFlashAttribute("successMessage",
                        "پرستار «" + nurse.getFullName() + "» ثبت شد و می‌تواند با نام کاربری «"
                                + nurse.getUser().getUsername() + "» وارد شود.");
                return "redirect:/nurses";
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("nurse.invalid", e.getMessage());
            }
        }
        populateFormModel(model, false, null);
        return "nurses/form";
    }

    // ---------- ویرایش ----------

    @GetMapping("/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        Nurse nurse = nurseService.getNurseById(id);
        model.addAttribute("nurse", toDto(nurse));
        populateFormModel(model, true, id);
        return "nurses/form";
    }

    @PostMapping("/{id}")
    public String updateNurse(@PathVariable Long id,
                              @Valid @ModelAttribute("nurse") NurseDTO dto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Nurse nurse = nurseService.updateNurse(id, dto);
                redirectAttributes.addFlashAttribute("successMessage",
                        "اطلاعات پرستار «" + nurse.getFullName() + "» به‌روزرسانی شد.");
                return "redirect:/nurses";
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("nurse.invalid", e.getMessage());
            }
        }
        populateFormModel(model, true, id);
        return "nurses/form";
    }

    // ---------- فعال/غیرفعال ----------

    /** غیرفعال‌کردن پرستار: حساب کاربری‌اش هم غیرفعال می‌شود (دیگر وارد سیستم نمی‌شود). */
    @PostMapping("/{id}/deactivate")
    public String deactivateNurse(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            nurseService.deactivateNurse(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "پرستار غیرفعال شد و حساب کاربری‌اش دیگر اجازه‌ی ورود ندارد.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/nurses";
    }

    @PostMapping("/{id}/activate")
    public String activateNurse(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            nurseService.activateNurse(id);
            redirectAttributes.addFlashAttribute("successMessage", "پرستار فعال شد.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/nurses";
    }

    // ---------- کمکی ----------

    private void populateFormModel(Model model, boolean editMode, Long nurseId) {
        model.addAttribute("editMode", editMode);
        model.addAttribute("nurseId", nurseId);
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("shifts", NurseShift.values());
    }

    /** موجودیت → DTO (فقط برای نمایش؛ بدون هیچ فراخوانیِ اضافی). */
    private static NurseDTO toDto(Nurse nurse) {
        var department = nurse.getDepartment();
        return new NurseDTO(nurse.getId(),
                (nurse.getUser() != null) ? nurse.getUser().getUsername() : null,
                null,
                nurse.getFirstName(), nurse.getLastName(), nurse.getNationalId(),
                nurse.getPhoneNumber(), nurse.getLicenseNumber(),
                (department != null) ? department.getId() : null,
                nurse.getShift(), nurse.isActive(),
                (department != null) ? department.getName() : null);
    }
}
