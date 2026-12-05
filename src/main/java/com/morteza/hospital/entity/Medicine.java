package com.morteza.hospital.entity;

import jakarta.persistence.*;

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

    @Column(nullable = false)
    private Boolean active = true;

    /** الزامی برای JPA */
    protected Medicine() {
    }

    public Medicine(String name, String description, String unit) {
        setName(name);
        this.description = description;
        setUnit(unit);
        this.active = true;
    }

    // ---------- منطق دامنه ----------

    public void updateMedicineInfo(String name, String description, String unit) {
        setName(name);
        this.description = description;
        setUnit(unit);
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

    private void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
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