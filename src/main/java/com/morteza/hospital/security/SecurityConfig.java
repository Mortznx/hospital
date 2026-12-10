package com.morteza.hospital.security;

import com.morteza.hospital.enums.UserRole;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final DoctorNoShowLogoutHandler doctorNoShowLogoutHandler;

    public SecurityConfig(DoctorNoShowLogoutHandler doctorNoShowLogoutHandler) {
        this.doctorNoShowLogoutHandler = doctorNoShowLogoutHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        String admin = UserRole.ADMIN.name();
        String receptionist = UserRole.RECEPTIONIST.name();
        String doctor = UserRole.DOCTOR.name();
        String accountant = UserRole.ACCOUNTANT.name();

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/error", "/css/**", "/js/**", "/images/**").permitAll()

                .requestMatchers("/users/**").hasRole(admin)

                // مالی: فقط مدیر و حسابدار
                .requestMatchers("/payments/**", "/invoices/**", "/reports/**")
                    .hasAnyRole(admin, accountant)

                // درمان: فقط مدیر و پزشک
                .requestMatchers("/medical-records/**", "/prescriptions/**", "/medicines/**")
                    .hasAnyRole(admin, doctor)

                // ثبت و تغییر بیمار فقط مدیر و پذیرش
                .requestMatchers(HttpMethod.POST, "/patients/**").hasAnyRole(admin, receptionist)

                // کادر بالینی و پذیرش
                .requestMatchers("/patients/**", "/doctors/**", "/departments/**", "/rooms/**",
                        "/beds/**", "/appointments/**", "/admissions/**")
                    .hasAnyRole(admin, receptionist, doctor)

                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard")
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler(doctorNoShowLogoutHandler)   // ثبت خودکار عدم حضور برای پزشک
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll());
        return http.build();
    }
}