package com.morteza.hospital.controller;

import com.morteza.hospital.dto.CreateUserDTO;
import com.morteza.hospital.dto.DoctorDTO;
import com.morteza.hospital.dto.UserDTO;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.UserMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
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

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;
    private final DoctorMapper doctorMapper;
    private final DepartmentService departmentService;
    /**
     * نقش‌های قابل انتخاب در فرم کاربر فقط با همین صفحه ساخته می‌شوند.
     * {@code DOCTOR} پروفایل پزشک لازم دارد و {@code NURSE} پروفایل پرستار؛ هر دو از
     * صفحه‌ی خودشان (پزشکان/پرستاران) ساخته می‌شوند، پس در این فهرست نیستند.
     */
    private static final List<UserRole> NON_DOCTOR_ROLES = Arrays.stream(UserRole.values())
            .filter(r -> r != UserRole.DOCTOR && r != UserRole.NURSE)
            .toList();

    public UserController(UserService userService, UserMapper userMapper, DoctorMapper doctorMapper,
                           DepartmentService departmentService) {
        this.userService = userService;
        this.userMapper = userMapper;
        this.doctorMapper = doctorMapper;
        this.departmentService = departmentService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String list(Model model) {
        List<UserDTO> users = userService.getAllUsers().stream()
                .map(userMapper::toDto)
                .sorted(Comparator.comparing((UserDTO u) -> u.username()))
                .toList();
        model.addAttribute("users", users);
        return "users/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("userForm", CreateUserDTO.empty());
        model.addAttribute("roles", NON_DOCTOR_ROLES);
        model.addAttribute("departments", departmentService.getAllDepartments());
        return "users/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("userForm") CreateUserDTO dto, BindingResult result,
                         Model model, RedirectAttributes ra) {
        if (dto.role() == UserRole.DOCTOR) {
            result.reject("user.role", "حساب پزشک از این فرم ساخته نمی‌شود؛ هنگام ثبت پزشک خودکار ایجاد می‌شود.");
        }
        if (dto.password() != null && !dto.password().equals(dto.confirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "تکرار رمز عبور با رمز عبور یکسان نیست.");
        }
        if (!result.hasErrors()) {
            try {
                User saved = userService.createUser(dto.username(), dto.password(), dto.role(),
                        dto.doctorId(), dto.departmentId());
                ra.addFlashAttribute("successMessage", "کاربر با موفقیت ساخته شد.");
                return "redirect:/users/" + saved.getId();
            } catch (DataIntegrityViolationException e) {
                // رایج‌ترین علت: نقش جدید (مثل WAREHOUSE) در ستون ENUM جدول users تعریف نشده است
                result.reject("user.invalid",
                        "ثبت کاربر در پایگاه داده انجام نشد؛ اگر نقش تازه‌ای انتخاب کرده‌اید، "
                        + "مهاجرت مربوطه (db/34_warehouse_role.sql) را اجرا کنید.");
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
                result.reject("user.invalid", e.getMessage());
            }
        }
        model.addAttribute("roles", NON_DOCTOR_ROLES);
        model.addAttribute("departments", departmentService.getAllDepartments());
        return "users/form";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails me, Model model) {
        var found = userMapper.toDto(userService.getUserById(id));
        model.addAttribute("user", found);
        model.addAttribute("selfId", me.getId());
        model.addAttribute("isReceptionist", found.role() == UserRole.RECEPTIONIST);
        populateOptions(model);
        return "users/details";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam UserRole role,
                             @RequestParam(required = false) Long doctorId, RedirectAttributes ra) {
        return run(id, ra, "نقش کاربر تغییر کرد.", () -> userService.changeUserRole(id, role, doctorId));
    }

    @PostMapping("/{id}/department")
    public String assignDepartment(@PathVariable Long id,
                                   @RequestParam(required = false) Long departmentId,
                                   RedirectAttributes ra) {
        return run(id, ra,
                departmentId == null ? "اتصال حساب به بخش حذف شد." : "بخش حساب به‌روزرسانی شد.",
                () -> userService.assignDepartment(id, departmentId));
    }

    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword, RedirectAttributes ra) {
        return run(id, ra, "رمز عبور تغییر کرد.", () -> userService.resetPassword(id, newPassword));
    }

    @PostMapping("/{id}/disable")
    public String disable(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails me,
                          RedirectAttributes ra) {
        if (me.getId().equals(id)) {
            ra.addFlashAttribute("errorMessage", "نمی‌توانید حساب خودتان را غیرفعال کنید.");
            return "redirect:/users/" + id;
        }
        return run(id, ra, "حساب کاربری غیرفعال شد.", () -> userService.disableUser(id));
    }

    @PostMapping("/{id}/enable")
    public String enable(@PathVariable Long id, RedirectAttributes ra) {
        return run(id, ra, "حساب کاربری فعال شد.", () -> userService.enableUser(id));
    }

    private String run(Long id, RedirectAttributes ra, String ok, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("successMessage", ok);
        } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/users/" + id;
    }

    private void populateOptions(Model model) {
        List<DoctorDTO> doctors = userService.getDoctorsWithoutAccount().stream()
                .map(doctorMapper::toDto).toList();
        model.addAttribute("roles", NON_DOCTOR_ROLES);
        model.addAttribute("doctors", doctors);
        model.addAttribute("departments", departmentService.getAllDepartments());
    }
}