package com.morteza.hospital.security;

/** عبارت‌های دسترسی @PreAuthorize؛ تنها جایی که نام نقش‌ها در عبارت‌ها نوشته می‌شود. */
public final class Access {

    private Access() {
    }

    public static final String ADMIN_ONLY = "hasRole('ADMIN')";
    public static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";
    public static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR')";
    public static final String MEDICAL_VIEW = "hasAnyRole('ADMIN','DOCTOR')";
    public static final String DOCTOR_ONLY = "hasRole('DOCTOR')";
    public static final String FINANCE = "hasAnyRole('ADMIN','ACCOUNTANT')";
}