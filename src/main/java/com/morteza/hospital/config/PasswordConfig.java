package com.morteza.hospital.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * تعریف PasswordEncoder برنامه. عمداً جدا از SecurityConfig است:
 * UserService و DataInitializer هم به آن نیاز دارند و تعریفش داخل SecurityConfig
 * وابستگی دوری می‌سازد (SecurityConfig به UserDetailsService و آن به سرویس‌ها).
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder(
            @Value("${hospital.security.bcrypt-strength:10}") int strength) {
        return new BCryptPasswordEncoder(strength);   // strength باید بین ۴ تا ۳۱ باشد
    }
}