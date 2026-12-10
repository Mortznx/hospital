package com.morteza.hospital.enums;

/** نوع داروی فیزیکی (شکل دارویی). مقدار در دیتابیس به‌صورت رشته ذخیره می‌شود. */
public enum MedicineType {
    TABLET,      // قرص
    CAPSULE,     // کپسول
    SYRUP,       // شربت
    INJECTION,   // آمپول
    OINTMENT,    // پماد
    GEL,         // ژل / کرم
    DROPS,       // قطره
    SPRAY,       // اسپری
    SUPPOSITORY, // شیاف
    PATCH,       // چسب
    OTHER        // سایر
}
