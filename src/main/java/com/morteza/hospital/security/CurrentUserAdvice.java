package com.morteza.hospital.security;

import com.morteza.hospital.enums.UserRole;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * فقط نمایش: دسترسی واقعی را SecurityConfig و @PreAuthorize اعمال می‌کنند.
 * اگر نقش‌ها عوض شد، این‌جا هم باید هماهنگ شود.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("me")
    public CurrentUser currentUser(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return null;
        }
        UserRole role = principal.getRole();
        return new CurrentUser(
                principal.getUsername(),
                role.name(),
                role == UserRole.ADMIN,
                role == UserRole.ADMIN || role == UserRole.RECEPTIONIST,                          // پذیرش و ثبت
                role == UserRole.DOCTOR,
                role == UserRole.ADMIN || role == UserRole.ACCOUNTANT,                            // مالی
                role == UserRole.ADMIN || role == UserRole.RECEPTIONIST || role == UserRole.DOCTOR,   // کادر بالینی
                role == UserRole.PHARMACY,                                                            // داروخانه
                role == UserRole.NURSE,                                                               // پرستار
                role == UserRole.WAREHOUSE);                                                          // انباردار
    }
}