package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * برنامه کاری هفتگی پزشک: یک ردیف = یک روز هفته در یک بازه ساعتی.
 * مثال: «شنبه تا چهارشنبه، ۸ تا ۱۴» یعنی ۵ ردیف.
 */
@Entity
@Table(name = "doctor_schedules")
public class DoctorSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    /** اختیاری؛ null یعنی بدون تاریخ پایان. */
    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(nullable = false)
    private Boolean active = true;

    /** الزامی برای JPA */
    protected DoctorSchedule() {
    }

    /** پزشک از طریق Doctor.addWorkSchedule(...) وصل می‌شود. */
    public DoctorSchedule(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                          LocalDate validFrom, LocalDate validUntil) {
        apply(dayOfWeek, startTime, endTime, validFrom, validUntil);
        this.active = true;
    }

    // ---------- منطق دامنه ----------

    public void updateSchedule(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                               LocalDate validFrom, LocalDate validUntil) {
        apply(dayOfWeek, startTime, endTime, validFrom, validUntil);
    }

    /** آیا زمان موردنظر داخل ساعات کاری این برنامه است؟ (ساعت پایان شامل نمی‌شود) */
    public boolean isAvailableAt(LocalDateTime dateTime) {
        if (dateTime == null || !isActive()) {
            return false;
        }
        LocalDate date = dateTime.toLocalDate();
        LocalTime time = dateTime.toLocalTime();

        boolean dateInRange = !date.isBefore(validFrom)
                && (validUntil == null || !date.isAfter(validUntil));

        return dateInRange
                && date.getDayOfWeek() == dayOfWeek
                && !time.isBefore(startTime)
                && time.isBefore(endTime);
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    // ---------- اعتبارسنجی (یک نقطه، چون فیلدها به هم وابسته‌اند) ----------

    private void apply(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                       LocalDate validFrom, LocalDate validUntil) {
        if (dayOfWeek == null || startTime == null || endTime == null || validFrom == null) {
            throw new IllegalArgumentException(
                    "dayOfWeek, startTime, endTime and validFrom must not be null");
        }
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        if (validUntil != null && validUntil.isBefore(validFrom)) {
            throw new IllegalArgumentException("validUntil must not be before validFrom");
        }
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
    }

    // ---------- Getter / Setter ----------

    public Long getId() {
        return id;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    /** فقط برای هماهنگی دوطرفه رابطه توسط Doctor (package-private). */
    void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    @Override
    public String toString() {
        return "DoctorSchedule{id=" + id + ", day=" + dayOfWeek
                + ", " + startTime + "-" + endTime + ", active=" + active + "}";
    }
}