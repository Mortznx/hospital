package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDate;
import java.util.Objects;

import com.morteza.hospital.enums.Gender;

@MappedSuperclass
public abstract class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "national_id", nullable = false, unique = true, length = 10)
    private String nationalId;

    @Column(name = "phone_number", length = 15)
    private String phoneNumber;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Column(length = 255)
    private String address;

    /** سازنده بدون پارامتر؛ الزامی برای JPA */
    protected Person() {
    }

    protected Person(String firstName, String lastName, String nationalId,
                     String phoneNumber, LocalDate birthDate,
                     Gender gender, String address) {
        setFirstName(firstName);
        setLastName(lastName);
        setNationalId(nationalId);
        this.phoneNumber = phoneNumber;
        setBirthDate(birthDate);
        this.gender = gender;
        this.address = address;
    }

    // ---------- منطق دامنه ----------

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** به‌روزرسانی اطلاعات عمومی؛ کد ملی عمداً قابل تغییر نیست. */
    public void updatePersonalInfo(String firstName, String lastName,
                                   String phoneNumber, LocalDate birthDate,
                                   Gender gender, String address) {
        setFirstName(firstName);
        setLastName(lastName);
        this.phoneNumber = phoneNumber;
        setBirthDate(birthDate);
        this.gender = gender;
        this.address = address;
    }

    // ---------- Getter / Setter ----------

    public Long getId() {
        return id;
    }

    // setId عمداً وجود ندارد: شناسه توسط دیتابیس تولید می‌شود.

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = requireNotBlank(firstName, "firstName");
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = requireNotBlank(lastName, "lastName");
    }

    public String getNationalId() {
        return nationalId;
    }

    public void setNationalId(String nationalId) {
        requireNotBlank(nationalId, "nationalId");
        if (!nationalId.matches("\\d{10}")) {
            throw new IllegalArgumentException("nationalId must be exactly 10 digits");
        }
        this.nationalId = nationalId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("birthDate cannot be in the future");
        }
        this.birthDate = birthDate;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    // ---------- کمکی ----------

    private static String requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    // ---------- equals / hashCode / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Person other)) return false;
        // کد ملی کلید طبیعی (Business Key) است
        return Objects.equals(nationalId, other.nationalId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nationalId);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + ", name=" + getFullName() + "}";
    }
}