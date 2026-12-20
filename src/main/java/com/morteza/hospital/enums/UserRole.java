package com.morteza.hospital.enums;

public enum UserRole {
    ADMIN,
    RECEPTIONIST,
    DOCTOR,
    ACCOUNTANT,
    PHARMACY,
    /** پرستار: فقط صفحه‌ی بیمارانِ خودش (بیماران بستری‌شده با پرستار مسئول = خودش). */
    NURSE,
    /** انباردار: فقط بخش انبار (درخواست‌های تجهیزات + موجودی انبار) — مشابه داروخانه. */
    WAREHOUSE
}