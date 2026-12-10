package com.morteza.hospital.security;

/** اطلاعات کاربر واردشده برای قالب‌ها (فقط نمایش یا مخفی‌کردن منو و دکمه‌ها). */
public record CurrentUser(String username, String role,
                          boolean admin, boolean frontDesk, boolean doctor,
                          boolean finance, boolean clinical, boolean pharmacy) {
}