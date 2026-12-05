package com.morteza.hospital.enums;

public enum InvoiceStatus {
    DRAFT,           // در حال تنظیم؛ اقلام قابل ویرایش
    ISSUED,          // نهایی‌شده، بدون پرداخت
    PARTIALLY_PAID,  // پرداخت ناقص
    PAID,            // تسویه‌شده
    CANCELLED        // لغو شده
}