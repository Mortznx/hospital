package com.morteza.hospital.exception;

public class ResourceNotFoundException extends RuntimeException {

    private final String resource;
    private final String resourceId;

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);   // پیام فنی برای لاگ
        this.resource = resource;
        this.resourceId = String.valueOf(id);
    }

    public String getResource() {
        return resource;
    }

    public String getResourceId() {
        return resourceId;
    }
}