package com.morteza.hospital.dto;

import java.util.List;

/**
 * مدل صفحه‌ی «کاردکس پرستاری»: اطلاعات شخصی بیمار + کارتکس بالینی (پرونده‌ها و گزارش‌ها).
 * صفحه‌ی کاردکس جای صفحه‌ی جزئیات بیمار را برای حساب پرستار می‌گیرد؛ بخش «دسترسی سریع»
 * ندارد و همه‌ی ردیف‌ها فقط خواندنی نمایش داده می‌شوند.
 */
public record KardexView(PatientDTO patient, List<KardexEntry> entries) {

    public boolean isEmpty() {
        return entries == null || entries.isEmpty();
    }
}
