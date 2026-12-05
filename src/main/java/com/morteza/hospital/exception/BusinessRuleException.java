package com.morteza.hospital.exception;

/**
 * والد همه‌ی خطاهای قانون کسب‌وکار (تکراری، تداخل نوبت، تخت غیرقابل‌استفاده و...).
 * پیام آن مستقیماً به کاربر نشان داده می‌شود؛ پس فارسی و بدون جزئیات فنی نوشته شود.
 */
public abstract class BusinessRuleException extends RuntimeException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}