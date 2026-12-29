package com.morteza.hospital.controller;

import com.morteza.hospital.dto.ChangePasswordDTO;
import com.morteza.hospital.dto.*;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/password")
    public String showForm(Model model) {
        model.addAttribute("passwordForm", new ChangePasswordDTO(null, null, null));
        return "profile/password";
    }

    @PostMapping("/password")
    public String change(@Valid @ModelAttribute("passwordForm") ChangePasswordDTO dto, BindingResult result,
                         @AuthenticationPrincipal CustomUserDetails principal, RedirectAttributes ra) {
        if (dto.newPassword() != null && !dto.newPassword().equals(dto.confirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "تکرار رمز عبور با رمز جدید یکسان نیست.");
        }
        if (!result.hasErrors()) {
            try {
                userService.changePassword(principal.getId(), dto.oldPassword(), dto.newPassword());
                ra.addFlashAttribute("successMessage", "رمز عبور با موفقیت تغییر کرد.");
                return "redirect:/profile/password";
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
                result.reject("password.invalid", e.getMessage());
            }
        }
        return "profile/password";
    }
}