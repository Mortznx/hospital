package com.morteza.hospital.exception;

/** موجودیت موردنظر پیدا نشد؛ مثلاً بیمار با شناسه‌ی ۱۵ وجود ندارد. */
public class ResourceNotFoundException extends RuntimeException {

    private final String resource;
    private final String resourceId;

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);   // پیام فنی برای لاگ
        this.resource = resource;
        this.resourceId = String.valueOf(id);
    }

    /** نام انگلیسی موجودیت (مثل "Patient"). */
    public String getResource() {
        return resource;
    }

    public String getResourceId() {
        return resourceId;
    }
}