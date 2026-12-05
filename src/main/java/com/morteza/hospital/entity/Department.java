package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * بخش‌های بیمارستان (قلب، مغز و اعصاب، اورژانس و...).
 */
@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "phone_number", length = 15)
    private String phoneNumber;

    @Column(nullable = false)
    private Boolean active = true;

    @OneToMany(mappedBy = "department")
    private List<Doctor> doctors = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    private List<Room> rooms = new ArrayList<>();

    /** الزامی برای JPA */
    protected Department() {
    }

    public Department(String name, String description, String phoneNumber) {
        setName(name);
        this.description = description;
        this.phoneNumber = phoneNumber;
        this.active = true;
    }

    // ---------- منطق دامنه ----------

    public void updateDepartmentInfo(String name, String description, String phoneNumber) {
        setName(name);
        this.description = description;
        this.phoneNumber = phoneNumber;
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

    // ---------- مدیریت روابط ----------
    // سمت مالک رابطه Doctor و Room هستند (کلید خارجی آن‌جاست)،
    // پس اضافه/حذف باید از طریق setDepartment در خود آن‌ها انجام شود.

    // ---------- Getter / Setter ----------

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public List<Doctor> getDoctors() {
        return Collections.unmodifiableList(doctors);
    }

    public List<Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    // ---------- equals / hashCode / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department other)) return false;
        // نام بخش کلید طبیعی (Business Key) است
        return Objects.equals(name, other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "Department{id=" + id + ", name=" + name + "}";
    }
}