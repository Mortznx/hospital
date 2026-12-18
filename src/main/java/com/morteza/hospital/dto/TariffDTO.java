package com.morteza.hospital.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** تعرفه‌ی پایه برای فرم/فهرست صفحه‌ی مدیریتی مالی. */
public record TariffDTO(
        Long id,
        @NotBlank(message = "کد تعرفه الزامی است")
        @Pattern(regexp = "[A-Za-z0-9_]{2,40}",
                message = "کد فقط حروف انگلیسی، عدد و آندرلاین (۲ تا ۴۰ نویسه)")
        String code,
        @NotBlank(message = "عنوان تعرفه الزامی است")
        @Size(max = 150) String title,
        @NotNull(message = "مبلغ تعرفه الزامی است")
        @DecimalMin(value = "0.00", message = "مبلغ نمی‌تواند منفی باشد")
        @Digits(integer = 10, fraction = 2, message = "حداکثر ۱۰ رقم صحیح و ۲ رقم اعشار")
        BigDecimal amount,
        Boolean active,
        LocalDateTime updatedAt) {
}
