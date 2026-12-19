package com.morteza.hospital.dto;

import com.morteza.hospital.enums.NurseShift;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * فرم/فهرست پرستار در صفحه‌ی مدیریت ({@code /nurses}).
 * <p>
 * {@code username} و {@code password} فقط در حالت «پرستار جدید» پر می‌شوند؛
 * در ویرایش، نام کاربری فقط نمایش داده می‌شود و رمز تغییر نمی‌کند.
 */
public record NurseDTO(
        Long id,

        /* ورودیِ ساختِ حساب کاربری (در ویرایش نادیده گرفته می‌شوند) */
        @Size(max = 50) String username,
        @Size(min = 6, max = 100) String password,

        @NotBlank(message = "نام پرستار الزامی است") @Size(max = 100) String firstName,
        @NotBlank(message = "نام خانوادگی پرستار الزامی است") @Size(max = 100) String lastName,
        @NotBlank(message = "کد ملی الزامی است")
        @Pattern(regexp = "\\d{10}", message = "کد ملی باید ۱۰ رقم باشد") String nationalId,
        @Size(max = 20) String phoneNumber,
        @NotBlank(message = "شماره نظام پرستاری الزامی است") @Size(max = 30) String licenseNumber,
        @NotNull(message = "بخش پرستار الزامی است") Long departmentId,
        @NotNull(message = "شیفت الزامی است") NurseShift shift,
        Boolean active,

        /* فقط خروجی */
        String departmentName) {
}
