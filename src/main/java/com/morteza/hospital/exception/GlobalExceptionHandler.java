package com.morteza.hospital.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.Map;

/** مدیریت متمرکز خطاها: پیام مناسب به‌جای صفحه‌ی خطای فنی. */
@ControllerAdvice(basePackages = "com.morteza.hospital.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** نام فارسی موجودیت‌ها برای پیام «پیدا نشد». */
    private static final Map<String, String> RESOURCE_LABELS = Map.ofEntries(
            Map.entry("Patient", "بیمار"),
            Map.entry("Doctor", "پزشک"),
            Map.entry("Department", "بخش"),
            Map.entry("Appointment", "نوبت"),
            Map.entry("MedicalRecord", "پرونده‌ی پزشکی"),
            Map.entry("Prescription", "نسخه"),
            Map.entry("PrescriptionItem", "قلم نسخه"),
            Map.entry("Medicine", "دارو"),
            Map.entry("Room", "اتاق"),
            Map.entry("Bed", "تخت"),
            Map.entry("Admission", "سابقه‌ی بستری"),
            Map.entry("Invoice", "صورت‌حساب"),
            Map.entry("Payment", "پرداخت"),
            Map.entry("User", "کاربر"));

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException e, Model model) {
        log.warn("Resource not found: {}", e.getMessage());
        String label = RESOURCE_LABELS.getOrDefault(e.getResource(), "اطلاعات");
        model.addAttribute("message", label + " موردنظر پیدا نشد.");
        return "error/404";
    }

    /** هر خطای قانون کسب‌وکار که Controller روی فرم خودش نگرفته باشد. */
    @ExceptionHandler(BusinessRuleException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleBusinessRule(BusinessRuleException e, Model model) {
        log.warn("Business rule violated: {}", e.getMessage());
        model.addAttribute("message", e.getMessage());
        return "error/409";
    }

    /** دو کاربر هم‌زمان یک رکورد را تغییر دادند (قفل خوش‌بینانه، مثل @Version در Bed). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleOptimisticLock(ObjectOptimisticLockingFailureException e, Model model) {
        log.warn("Optimistic locking failure: {}", e.getMessage());
        model.addAttribute("message", "این اطلاعات هم‌زمان توسط کاربر دیگری تغییر کرد. لطفاً دوباره تلاش کنید.");
        return "error/409";
    }
}