package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * یک قلم «تجهیزات» قابل درخواست توسط پرستار (کاتالوگ).
 * <p>
 * توجه: این کلاس فقط <b>کاتالوگ</b> است (نام و واحد) تا پرستار بتواند تجهیزات را
 * جست‌وجو و انتخاب کند. موجودیت مستقلِ «موجودی انبار» و نقش «انباردار» در دور بعدی
 * اضافه می‌شود و تعداد موجودی از همان‌جا مدیریت می‌شود؛ به همین دلیل این‌جا هیچ
 * فیلد موجودی نگه داشته نشده است تا دو منبع حقیقت نداشته باشیم.
 */
@Entity
@Table(name = "equipments")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    /** واحد شمارش؛ مثلاً «عدد»، «ست»، «بسته». */
    @Column(length = 30)
    private String unit;

    /** موجودی انبار؛ با «پرینت» درخواست توسط انباردار کاهش می‌یابد (هرگز منفی نمی‌شود). */
    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity = 0;

    /**
     * قیمت واحد برای بیمار (تومان). انباردار آن را در «لیست موجودی انبار» ثبت/تغییر می‌دهد.
     * <p>
     * {@code 0} یعنی این قلم <b>رایگان</b> است و هیچ ردیفی روی صورت‌حساب بیمار نمی‌سازد.
     * قیمت در لحظه‌ی «تایید دریافت» بخش در صورت‌حساب قفل می‌شود؛ تغییر بعدی قیمت،
     * صورت‌حساب‌های قبلی را دست نمی‌زند.
     */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    /** الزامی برای JPA */
    protected Equipment() {
    }

    public Equipment(String name, String unit) {
        setName(name);
        this.unit = (unit == null || unit.isBlank()) ? null : unit.trim();
        this.stockQuantity = 0;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public Equipment(String name, String unit, int stockQuantity) {
        this(name, unit);
        this.stockQuantity = Math.max(stockQuantity, 0);
    }

    public Equipment(String name, String unit, int stockQuantity, BigDecimal price) {
        this(name, unit, stockQuantity);
        updatePrice(price);
    }

    /**
     * ثبت/تغییر قیمت واحد توسط انباردار.
     * قیمت نمی‌تواند منفی باشد؛ {@code 0} یعنی رایگان.
     */
    public void updatePrice(BigDecimal newPrice) {
        BigDecimal value = (newPrice == null) ? BigDecimal.ZERO : newPrice;
        if (value.signum() < 0) {
            throw new IllegalArgumentException("قیمت تجهیزات نمی‌تواند منفی باشد.");
        }
        this.price = value;
    }

    /** آیا این قلم برای بیمار هزینه دارد؟ (قیمت بزرگ‌تر از صفر) */
    public boolean isPayable() {
        return price != null && price.signum() > 0;
    }

    public void updateInfo(String name, String unit) {
        setName(name);
        this.unit = (unit == null || unit.isBlank()) ? null : unit.trim();
    }

    /**
     * کسر موجودی هنگام پرینت درخواست توسط انباردار.
     * اگر موجودی کافی نباشد هیچ چیز تغییر نمی‌کند و خطا با پیام فارسی برمی‌گردد
     * (طبق تصمیم: پرینت در این حالت انجام نمی‌شود و موجودی هرگز منفی نمی‌شود).
     */
    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("تعداد کسرشده باید بزرگ‌تر از صفر باشد.");
        }
        if (stockQuantity < quantity) {
            throw new IllegalStateException("موجودی تجهیزات «" + name + "» کافی نیست (موجود: "
                    + stockQuantity + "، موردنیاز: " + quantity + ")");
        }
        stockQuantity -= quantity;
    }

    /** افزودن موجودی (برای آینده‌ی «ورود کالا به انبار»). */
    public void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("تعداد افزوده باید بزرگ‌تر از صفر باشد.");
        }
        stockQuantity += quantity;
    }

    /** آیا برای این تعداد موجودی کافی است؟ (کنترل قبل از کسر، برای پیام خطای دقیق‌تر) */
    public boolean hasStockFor(int quantity) {
        return stockQuantity >= quantity;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    private void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("نام تجهیزات الزامی است.");
        }
        this.name = name.trim();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getUnit() { return unit; }
    public Integer getStockQuantity() { return stockQuantity; }
    public BigDecimal getPrice() { return price == null ? BigDecimal.ZERO : price; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Equipment{id=" + id + ", name=" + name + "}";
    }
}
