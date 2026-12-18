package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * تعرفه‌ی پایه (قیمت‌های پایه‌ی بیمارستان) که فقط مدیر سیستم آن را تعیین/تغییر می‌دهد.
 * <p>
 * سه ردیف سیستمی با کدهای ثابت از پیش ساخته می‌شوند و مبنای محاسبه‌ی خودکار صورت‌حساب‌اند:
 * <ul>
 *   <li>{@code VISIT} — ویزیت سرپایی (هنگام ثبت نوبت)</li>
 *   <li>{@code ADMISSION_BASE} — پایه‌ی بستری (هنگام بستری کردن)</li>
 *   <li>{@code INPATIENT_DAY} — اقامت شبانه‌ی بستری (هر شب)</li>
 * </ul>
 * مدیر می‌تواند مبلغ/عنوان را تغییر دهد، تعرفه را غیرفعال کند (⇒ صفر حساب می‌شود) و
 * تعرفه‌ی دلخواه تازه هم اضافه کند.
 */
@Entity
@Table(name = "tariffs")
public class Tariff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** کد یکتای تعرفه (حروف بزرگ/عدد/آندرلاین). بعد از ساخت تغییر نمی‌کند. */
    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String title;

    /** مبلغ به تومان. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    /** الزامی برای JPA */
    protected Tariff() {
    }

    public Tariff(String code, String title, BigDecimal amount) {
        this.code = requireCode(code);
        setTitle(title);
        setAmount(amount);
        this.active = true;
        this.updatedAt = LocalDateTime.now();
    }

    // ---------- منطق دامنه ----------

    public void updateTariff(String title, BigDecimal amount) {
        setTitle(title);
        setAmount(amount);
        this.updatedAt = LocalDateTime.now();
    }

    public void activate() {
        this.active = true;
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    private void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("عنوان تعرفه الزامی است.");
        }
        this.title = title.trim();
    }

    private void setAmount(BigDecimal amount) {
        if (amount == null) {
            this.amount = BigDecimal.ZERO;
            return;
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("مبلغ تعرفه نمی‌تواند منفی باشد.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("مبلغ تعرفه حداکثر ۲ رقم اعشار دارد.");
        }
        this.amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static String requireCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("کد تعرفه الزامی است.");
        }
        String normalized = code.trim().toUpperCase();
        if (!normalized.matches("[A-Z0-9_]{2,40}")) {
            throw new IllegalArgumentException(
                    "کد تعرفه فقط حروف انگلیسی، عدد و آندرلاین (۲ تا ۴۰ نویسه) است.");
        }
        return normalized;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public String toString() {
        return "Tariff{code=" + code + ", amount=" + amount + "}";
    }
}