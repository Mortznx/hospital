package com.morteza.hospital.controller;

import com.morteza.hospital.dto.DepartmentDTO;
import com.morteza.hospital.dto.DoctorDTO;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.enums.Gender;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.DepartmentMapper;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.DoctorService;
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
@RequestMapping("/doctors")
public class DoctorController {

    /** مشاهده برای همه‌ی کاربران واردشده؛ تغییر فقط برای مدیر. */
    private static final String CAN_MODIFY = "hasRole('ADMIN')";

    private static final int MAX_PAGE_SIZE = 100;

    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final DoctorMapper doctorMapper;
    private final DepartmentMapper departmentMapper;

    public DoctorController(DoctorService doctorService,
                            DepartmentService departmentService,
                            DoctorMapper doctorMapper,
                            DepartmentMapper departmentMapper) {
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        this.doctorMapper = doctorMapper;
        this.departmentMapper = departmentMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    public String listDoctors(@RequestParam(required = false) Long departmentId,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size,
                              @AuthenticationPrincipal CustomUserDetails me,
                              Model model) {
        Page<DoctorDTO> doctors;
        Long scopeDepartmentId = scopeDepartmentId(me);
        if (scopeDepartmentId != null) {
            // حساب پذیرش متصل به بخش: فقط پزشکان همان بخش (پارامتر فیلتر نادیده گرفته می‌شود)
            PageRequest pageable = PageRequest.of(
                    Math.max(page, 0),
                    Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                    Sort.by("lastName", "firstName"));
            doctors = doctorService.getDoctorsByDepartmentPaged(scopeDepartmentId, pageable)
                    .map(doctorMapper::toDto);
            model.addAttribute("scopeDepartmentName",
                    departmentService.getDepartmentById(scopeDepartmentId).getName());
        } else if (departmentId != null) {
            doctors = new PageImpl<>(doctorService.getDoctorsByDepartment(departmentId).stream()
                    .map(doctorMapper::toDto)
                    .toList());
        } else {
            PageRequest pageable = PageRequest.of(
                    Math.max(page, 0),
                    Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                    Sort.by("lastName", "firstName"));
            doctors = doctorService.getAllDoctors(pageable).map(doctorMapper::toDto);
        }
        model.addAttribute("doctorsPage", doctors);
        model.addAttribute("departments", allDepartments());   // برای فیلتر بخش
        model.addAttribute("departmentId", departmentId);
        return "doctors/list";
    }

    @GetMapping("/{id}")
    public String showDoctorDetails(@PathVariable Long id, Model model) {
        model.addAttribute("doctor", doctorMapper.toDto(doctorService.getDoctorById(id)));
        return "doctors/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(CAN_MODIFY)
    public String showCreateDoctorForm(Model model) {
        model.addAttribute("doctor", DoctorDTO.empty());
        populateFormModel(model, false, null);
        return "doctors/form";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String createDoctor(@Valid @ModelAttribute("doctor") DoctorDTO dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Doctor saved = doctorService.registerDoctor(dto);
                redirectAttributes.addFlashAttribute("successMessage", "پزشک با موفقیت ثبت شد.");
                return "redirect:/doctors/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                result.reject("doctor.invalid", e.getMessage());   // مثل کد تکراری یا بخش غیرفعال
            }
        }
        populateFormModel(model, false, null);
        return "doctors/form";
    }

    // ---------- ویرایش ----------

    @GetMapping("/{id}/edit")
    @PreAuthorize(CAN_MODIFY)
    public String showEditDoctorForm(@PathVariable Long id, Model model) {
        model.addAttribute("doctor", doctorMapper.toDto(doctorService.getDoctorById(id)));
        populateFormModel(model, true, id);
        return "doctors/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize(CAN_MODIFY)
    public String updateDoctor(@PathVariable Long id,
                               @Valid @ModelAttribute("doctor") DoctorDTO dto,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                doctorService.updateDoctor(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "اطلاعات پزشک به‌روزرسانی شد.");
                return "redirect:/doctors/" + id;
            } catch (IllegalArgumentException | IllegalStateException e) {
                result.reject("doctor.invalid", e.getMessage());
            }
        }
        populateFormModel(model, true, id);
        return "doctors/form";
    }

    // ---------- فعال/غیرفعال ----------

    @PostMapping("/{id}/deactivate")
    @PreAuthorize(CAN_MODIFY)
    public String deactivateDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            doctorService.deactivateDoctor(id);
            redirectAttributes.addFlashAttribute("successMessage", "پزشک غیرفعال شد.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/doctors/" + id;
    }

    /** اضافه‌ی من: سرویس activateDoctor دارد و بدون این مسیر پزشک غیرفعال هرگز فعال نمی‌شد. */
    @PostMapping("/{id}/activate")
    @PreAuthorize(CAN_MODIFY)
    public String activateDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        doctorService.activateDoctor(id);
        redirectAttributes.addFlashAttribute("successMessage", "پزشک فعال شد.");
        return "redirect:/doctors/" + id;
    }

    // ---------- کمکی ----------

    private void populateFormModel(Model model, boolean editMode, Long doctorId) {
        model.addAttribute("editMode", editMode);
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("genders", Gender.values());
        // قالب گزینه‌ی بخش غیرفعال را غیرقابل‌انتخاب می‌کند (به‌جز بخش فعلی پزشک)
        model.addAttribute("departments", allDepartments());
    }

    private List<DepartmentDTO> allDepartments() {
        return departmentService.getAllDepartments().stream()
                .map(departmentMapper::toDto)
                .toList();
    }


    /** حساب پذیرش متصل به بخش → شناسه‌ی همان بخش؛ در غیر این صورت null (نمایش همه). */
    private static Long scopeDepartmentId(CustomUserDetails me) {
        if (me == null || me.getRole() != UserRole.RECEPTIONIST) {
            return null;
        }
        return me.getDepartmentId();
    }
}
