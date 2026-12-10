package com.morteza.hospital.security;

import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.UserRole;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** تبدیل حساب کاربری ما به قالبی که Spring Security می‌شناسد. */
public class CustomUserDetails implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String username;
    private String passwordHash;          // بعد از ورود موفق پاک می‌شود
    private final UserRole role;
    private final boolean enabled;
    private final Long doctorId;          // فقط برای کاربر پزشک؛ در غیر این صورت null
    private final Long departmentId;      // فقط برای کاربر پذیرش؛ در غیر این صورت null

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
        this.doctorId = (user.getDoctorProfile() != null) ? user.getDoctorProfile().getId() : null;
        this.departmentId = (user.getDepartment() != null) ? user.getDepartment().getId() : null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));   // ADMIN -> ROLE_ADMIN
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    /** حساب غیرفعال نمی‌تواند وارد شود. */
    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /** Spring بعد از احراز هویت صدا می‌زند تا هش رمز در Session نماند. */
    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    public Long getId() {
        return id;
    }

    public UserRole getRole() {
        return role;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    // برای مدیریت Sessionها، دو کاربر با نام کاربری یکسان یکی حساب می‌شوند
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomUserDetails other)) return false;
        return Objects.equals(username, other.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username);
    }

    /** عمداً هش رمز در خروجی نیست. */
    @Override
    public String toString() {
        return "CustomUserDetails{username=" + username + ", role=" + role + "}";
    }
}