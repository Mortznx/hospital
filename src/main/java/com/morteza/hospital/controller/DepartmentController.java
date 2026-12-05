package com.morteza.hospital.controller;

import com.morteza.hospital.dto.DepartmentDTO;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.DepartmentMapper;
import com.morteza.hospital.service.DepartmentService;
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

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/departments")
public class DepartmentController {

    /** مشاهده برای همه‌ی کاربران واردشده؛ تغییر فقط برای مدیر. */
    private static final String CAN_MODIFY = "hasRole('ADMIN')";

    private final DepartmentService departmentService;
    private final DepartmentMapper departmentMapper;

    public DepartmentController(DepartmentService departmentService, DepartmentMapper departmentMapper) {
        this.departmentService = departmentService;
        this.departmentMapper = departmentMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String listDepartments(Model model) {
        List<DepartmentDTO> departments = departmentService.getAllDepartments().stream()
                .map(departmentMapper::toDto)
                .sorted(Comparator.comparing(DepartmentDTO::name))
                .toList();
        model.addAttribute("departments", departments);
        return "departments/list";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(CAN_MODIFY)
    public String showCreateDepartmentForm(Model model) {
        model.addAttribute("department", new DepartmentDTO(null, null, null, null, null));
        return "departments/form";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String createDepartment(@Valid @ModelAttribute("department") DepartmentDTO dto,
                                   BindingResult result,
                                   RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Department saved = departmentService.createDepartment(departmentMapper.toEntity(dto));
                redirectAttributes.addFlashAttribute("successMessage", "بخش با موفقیت ثبت شد.");
                return "redirect:/departments/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("department.invalid", e.getMessage());
            }
        }
        return "departments/form";
    }

    // ---------- جزئیات و ویرایش (در یک صفحه) ----------

    @GetMapping("/{id}")
    public String showDepartmentDetails(@PathVariable Long id, Model model) {
        Department department = departmentService.getDepartmentById(id);
        model.addAttribute("department", departmentMapper.toDto(department));
        model.addAttribute("departmentId", id);
        model.addAttribute("departmentActive", department.isActive());
        return "departments/details";
    }

    @PostMapping("/{id}")
    @PreAuthorize(CAN_MODIFY)
    public String updateDepartment(@PathVariable Long id,
                                   @Valid @ModelAttribute("department") DepartmentDTO dto,
                                   BindingResult result,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                departmentService.updateDepartment(id, departmentMapper.toEntity(dto));
                redirectAttributes.addFlashAttribute("successMessage", "اطلاعات بخش به‌روزرسانی شد.");
                return "redirect:/departments/" + id;
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("department.invalid", e.getMessage());
            }
        }
        // فیلد active در فرم نیست؛ وضعیت واقعی را دوباره می‌خوانیم
        model.addAttribute("departmentId", id);
        model.addAttribute("departmentActive", departmentService.getDepartmentById(id).isActive());
        return "departments/details";
    }

    // ---------- فعال/غیرفعال (اضافه‌ی من) ----------

    @PostMapping("/{id}/deactivate")
    @PreAuthorize(CAN_MODIFY)
    public String deactivateDepartment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            departmentService.deactivateDepartment(id);
            redirectAttributes.addFlashAttribute("successMessage", "بخش غیرفعال شد.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/departments/" + id;
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize(CAN_MODIFY)
    public String activateDepartment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        departmentService.activateDepartment(id);
        redirectAttributes.addFlashAttribute("successMessage", "بخش فعال شد.");
        return "redirect:/departments/" + id;
    }
}