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
        String pharmacy = UserRole.PHARMACY.name();
        String nurse = UserRole.NURSE.name();
        String warehouse = UserRole.WAREHOUSE.name();

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/error", "/css/**", "/js/**", "/images/**").permitAll()

                .requestMatchers("/users/**").hasRole(admin)

                // تعرفه‌های پایه: فقط مدیر سیستم (حتی حسابدار هم دسترسی ندارد)
                .requestMatchers("/finance/tariffs/**", "/finance/tariffs").hasRole(admin)

                // مالی: فقط مدیر و حسابدار
                .requestMatchers("/payments/**", "/invoices/**", "/reports/**")
                    .hasAnyRole(admin, accountant)

                // پرونده‌ی پزشکی: مدیر/پزشک کامل؛ پذیرش و پرستار فقط مشاهده (بدون ویرایش/ساخت/نسخه)
                .requestMatchers("/medical-records/new").hasAnyRole(admin, doctor)
                .requestMatchers(HttpMethod.GET, "/medical-records", "/medical-records/*")
                    .hasAnyRole(admin, receptionist, doctor, nurse)
                .requestMatchers(HttpMethod.POST, "/medical-records").hasAnyRole(admin, doctor)
                .requestMatchers(HttpMethod.POST, "/medical-records/*").hasAnyRole(admin, doctor)

                // گزارش بخش: مدیر + مسئول بخش (پذیرش) ثبت می‌کنند؛ مشاهده برای کادر بالینی
                .requestMatchers("/ward-reports/new").hasAnyRole(admin, receptionist)
                .requestMatchers(HttpMethod.POST, "/ward-reports").hasAnyRole(admin, receptionist)
                .requestMatchers("/ward-reports/**").hasAnyRole(admin, receptionist, doctor, nurse)

                // نسخه و پرونده: فقط مدیر و پزشک
                .requestMatchers("/prescriptions/**", "/medical-records/**")
                    .hasAnyRole(admin, doctor)
                // داروخانه: فقط داروها و مسیر pharmacy (جست‌وجوی دارو برای فرم پزشک هم باز است)
                .requestMatchers(HttpMethod.GET, "/medicines/search").hasAnyRole(admin, doctor, pharmacy)
                .requestMatchers("/medicines/**").hasAnyRole(admin, doctor, pharmacy)
                .requestMatchers("/pharmacy/**").hasAnyRole(admin, pharmacy)

                // انبار: فقط انباردار (و مدیر برای پشتیبانی) — مثل بخش داروخانه
                .requestMatchers("/warehouse/**").hasAnyRole(admin, warehouse)

                // درخواست‌های تجهیزات بخش: کاربر بخش (پذیرشِ متصل به بخش) و مدیر
                .requestMatchers("/department/equipment-requests", "/department/equipment-requests/**")
                    .hasAnyRole(admin, receptionist)

                // کاردکس پرستاری (صفحه، دستور پزشک، درخواست تجهیزات): فقط پرستار
                .requestMatchers("/patients/*/kardex", "/patients/*/kardex/**").hasRole(nurse)
                .requestMatchers("/nurse/**").hasRole(nurse)
                .requestMatchers(HttpMethod.GET, "/equipments/search").hasAnyRole(admin, nurse, warehouse)

                // ثبت و تغییر بیمار فقط مدیر و پذیرش
                .requestMatchers(HttpMethod.POST, "/patients/**").hasAnyRole(admin, receptionist)

                // پرستار: فقط فهرست/جزئیات بیماران و مشاهده‌ی بستری‌های همان بیماران
                // (محدودیت «فقط بیماران خودش» در NurseAccessGuard اعمال می‌شود)
                .requestMatchers(HttpMethod.GET, "/patients", "/patients/*",
                        "/admissions", "/admissions/*")
                    .hasAnyRole(admin, receptionist, doctor, nurse)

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