package com.morteza.hospital.config;

import com.morteza.hospital.entity.Department;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.enums.MedicineType;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.MedicineService;
import com.morteza.hospital.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;

/**
 * داده‌ی اولیه‌ی برنامه. در هر بار اجرا بی‌خطر است (idempotent):
 * - حساب مدیر فقط وقتی ساخته می‌شود که هیچ ADMIN ای وجود نداشته باشد.
 * - داده‌ی نمونه فقط با تنظیم hospital.init.sample-data=true و بر اساس نام یکتا ساخته می‌شود.
 *
 * عمداً @Transactional نیست: هر ساخت داخل سرویس تراکنش خودش را دارد. اگر این کلاس تراکنش
 * می‌داشت، گرفتن DuplicateResourceException تراکنش بیرونی را rollback-only می‌کرد.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    // حروف مبهم (O، 0، I، l، 1) عمداً حذف شده‌اند
    private static final String PASSWORD_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int GENERATED_PASSWORD_LENGTH = 16;

    private record SampleDepartment(String name, String description) {
    }

    private record SampleMedicine(String name, String description, String unit,
                                 MedicineType type, int stock, String price) {
    }

    private static final List<SampleDepartment> SAMPLE_DEPARTMENTS = List.of(
            new SampleDepartment("قلب", "تشخیص و درمان بیماری‌های قلب و عروق"),
            new SampleDepartment("مغز و اعصاب", "تشخیص و درمان بیماری‌های مغز و سیستم عصبی"),
            new SampleDepartment("اورژانس", "پذیرش و درمان فوری بیماران حاد"),
            new SampleDepartment("داخلی", "تشخیص و درمان بیماری‌های داخلی بزرگسالان"),
            new SampleDepartment("ارتوپدی", "تشخیص و درمان بیماری‌های استخوان و مفاصل"));

    private static final List<SampleMedicine> SAMPLE_MEDICINES = List.of(
            new SampleMedicine("استامینوفن ۵۰۰ میلی‌گرم", "مسکن و تب‌بر", "قرص", MedicineType.TABLET, 500, "1500"),
            new SampleMedicine("ایبوپروفن ۴۰۰ میلی‌گرم", "ضدالتهاب غیراستروئیدی", "قرص", MedicineType.TABLET, 400, "2000"),
            new SampleMedicine("آموکسی‌سیلین ۵۰۰ میلی‌گرم", "آنتی‌بیوتیک", "کپسول", MedicineType.CAPSULE, 300, "4500"),
            new SampleMedicine("امپرازول ۲۰ میلی‌گرم", "کاهنده‌ی ترشح اسید معده", "کپسول", MedicineType.CAPSULE, 300, "3200"),
            new SampleMedicine("متفورمین ۵۰۰ میلی‌گرم", "کاهنده‌ی قند خون", "قرص", MedicineType.TABLET, 300, "1800"),
            new SampleMedicine("دیکلوفناک ۷۵ میلی‌گرم", "ضدالتهاب و مسکن", "آمپول", MedicineType.INJECTION, 100, "9000"),
            new SampleMedicine("سرم نمکی ۰٫۹٪", "محلول وریدی", "کیسه", MedicineType.OTHER, 80, "35000"),
            new SampleMedicine("شربت سرماخوردگی بزرگسالان", "ضدسرفه و خلط‌آور", "شیشه", MedicineType.SYRUP, 60, "28000"),
            new SampleMedicine("پماد سیدالامل", "ضدعفونی و ترمیم زخم", "تیوب", MedicineType.OINTMENT, 70, "41000"));

    private final UserService userService;
    private final DepartmentService departmentService;
    private final MedicineService medicineService;
    private final String adminUsername;
    private final String adminPassword;
    private final boolean sampleDataEnabled;

    public DataInitializer(UserService userService,
                           DepartmentService departmentService,
                           MedicineService medicineService,
                           @Value("${hospital.init.admin.username:admin}") String adminUsername,
                           @Value("${hospital.init.admin.password:}") String adminPassword,
                           @Value("${hospital.init.sample-data:false}") boolean sampleDataEnabled) {
        this.userService = userService;
        this.departmentService = departmentService;
        this.medicineService = medicineService;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.sampleDataEnabled = sampleDataEnabled;
    }

    /** بعد از آماده‌شدن کامل برنامه (دیتابیس، تراکنش‌ها و PasswordEncoder) اجرا می‌شود. */
    @Override
    public void run(ApplicationArguments args) {
        createAdminIfAbsent();
        if (sampleDataEnabled) {
            SAMPLE_DEPARTMENTS.forEach(d -> createIfAbsent("department " + d.name(),
                    () -> departmentService.createDepartment(
                            new Department(d.name(), d.description(), null))));
            SAMPLE_MEDICINES.forEach(m -> createIfAbsent("medicine " + m.name(),
                    () -> medicineService.createMedicine(
                            new Medicine(m.name(), m.description(), m.unit(),
                                    LocalDate.now().getYear(), m.stock(), m.type(),
                                    new java.math.BigDecimal(m.price())))));
        }
    }

    // ---------- حساب مدیر ----------

    /**
     * اگر ساخت شکست بخورد (رمز کوتاه، نام کاربری گرفته‌شده)، خطا عمداً پرتاب می‌شود و برنامه
     * بالا نمی‌آید: برنامه‌ی بدون مدیر قابل‌استفاده نیست و بی‌صدا ادامه دادن بدتر است.
     */
    private void createAdminIfAbsent() {
        if (userService.existsByRole(UserRole.ADMIN)) {
            log.debug("An admin account already exists; skipping initial admin creation.");
            return;
        }
        boolean generated = adminPassword.isBlank();
        String password = generated ? generatePassword() : adminPassword;

        userService.createUser(adminUsername, password, UserRole.ADMIN);

        if (generated) {
            log.warn("==============================================================");
            log.warn("Initial admin account created.  username: {}  password: {}", adminUsername, password);
            log.warn("This password is shown ONLY ONCE. Save it and change it after login.");
            log.warn("==============================================================");
        } else {
            log.info("Initial admin account '{}' created.", adminUsername);
        }
    }

    // ---------- کمکی ----------

    /** فقط «تکراری بودن» نادیده گرفته می‌شود؛ هر خطای دیگر (مثل داده‌ی نامعتبر) پرتاب می‌شود. */
    private void createIfAbsent(String label, Runnable creator) {
        try {
            creator.run();
            log.info("Sample data created: {}", label);
        } catch (DuplicateResourceException e) {
            log.debug("Sample data already exists, skipped: {}", label);
        }
    }

    private String generatePassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(GENERATED_PASSWORD_LENGTH);
        for (int i = 0; i < GENERATED_PASSWORD_LENGTH; i++) {
            sb.append(PASSWORD_ALPHABET.charAt(random.nextInt(PASSWORD_ALPHABET.length())));
        }
        return sb.toString();
    }
}