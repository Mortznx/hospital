package com.morteza.hospital.entity;

import jakarta.persistence.*;

import com.morteza.hospital.enums.MedicineType;

import java.time.LocalDate;
import java.util.Objects;

/**
 * فهرست داروهای قابل تجویز. مدیریت موجودی انبار در این نسخه نیست.
 */
@Entity
@Table(name = "medicines")
public class Medicine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    /** مثل: قرص، آمپول، میلی‌لیتر */
    @Column(nullable = false, length = 30)
    private String unit;

    /** سال ساخت (میلادی)؛ برای داروهای بدون تاریخ، سال جاری ثبت می‌شود. */
    @Column(name = "manufacture_year")
    private Integer manufactureYear;

    /** موجودی فعلی انبار. */
    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity = 0;

    /** شکل دارویی (کپسول، پماد و ...). */
    @Enumerated(EnumType.STRING)
    @Column(name = "medicine_type", nullable = false, length = 30)
    private MedicineType medicineType = MedicineType.OTHER;

    @Column(nullable = false)
    private Boolean active = true;

    /** برای جلوگیری از کسر هم‌زمان موجودی در چاپ نسخه. */
    @Version
    private Long version;

    /** الزامی برای JPA */
    protected Medicine() {
    }

    public Medicine(String name, String description, String unit) {
        this(name, description, unit, LocalDate.now().getYear(), 0, MedicineType.OTHER);
    }

    public Medicine(String name, String description, String unit,
                    Integer manufactureYear, Integer stockQuantity, MedicineType medicineType) {
        setName(name);
        this.description = description;
        setUnit(unit);
        setManufactureYear(manufactureYear);
        setStockQuantity(stockQuantity == null ? 0 : stockQuantity);
        this.medicineType = medicineType == null ? MedicineType.OTHER : medicineType;
        this.active = true;
    }

    // ---------- منطق دامنه ----------

    public void updateMedicineInfo(String name, String description, String unit,
                                   Integer manufactureYear, Integer stockQuantity,
                                   MedicineType medicineType) {
        setName(name);
        this.description = description;
        setUnit(unit);
        setManufactureYear(manufactureYear);
        setStockQuantity(stockQuantity);
        this.medicineType = medicineType == null ? MedicineType.OTHER : medicineType;
    }

    /** کسر مقدار از موجودی. اگر موجودی کافی نباشد هیچ چیز تغییر نمی‌کند. */
    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (stockQuantity < quantity) {
            throw new IllegalStateException(
                    "موجودی داروی «" + name + "» کافی نیست (موجود: " + stockQuantity + "، موردنیاز: " + quantity + ")");
        }
        stockQuantity -= quantity;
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

    // ---------- Getter / Setter ----------

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getUnit() { return unit; }
    public Integer getManufactureYear() { return manufactureYear; }
    public Integer getStockQuantity() { return stockQuantity; }
    public MedicineType getMedicineType() { return medicineType; }

    private void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
    }

    private void setManufactureYear(Integer year) {
        if (year != null && (year < 1900 || year > 2200)) {
            throw new IllegalArgumentException("manufactureYear must be between 1900 and 2200");
        }
        this.manufactureYear = year;
    }

    private void setStockQuantity(Integer stockQuantity) {
        if (stockQuantity == null || stockQuantity < 0) {
            throw new IllegalArgumentException("stockQuantity must not be negative");
        }
        this.stockQuantity = stockQuantity;
    }

    private void setUnit(String unit) {
        if (unit == null || unit.isBlank()) {
            throw new IllegalArgumentException("unit must not be blank");
        }
        this.unit = unit.trim();
    }

    // ---------- equals / hashCode / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Medicine other)) return false;
        return Objects.equals(name, other.name); // کلید طبیعی
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "Medicine{id=" + id + ", name=" + name + "}";
    }
}