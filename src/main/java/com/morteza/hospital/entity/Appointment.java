package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import com.morteza.hospital.enums.AppointmentStatus;
/**
 * نوبت ملاقات بیمار با پزشک. این کلاس فقط وضعیت خودش را مدیریت می‌کند؛
 * بررسی تداخل زمانی و ساعات کاری وظیفه AppointmentService است.
 */
@Entity
@Table(name = "appointments",
       indexes = @Index(name = "idx_appointment_doctor_time",
                        columnList = "doctor_id, appointment_date_time"))
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false, updatable = false)
    private Doctor doctor;

    @Column(name = "appointment_date_time", nullable = false)
    private LocalDateTime appointmentDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    protected Appointment() {
    }

    public Appointment(Patient patient, Doctor doctor,
                       LocalDateTime appointmentDateTime, String reason) {
        if (patient == null || doctor == null) {
            throw new IllegalArgumentException("patient and doctor must not be null");
        }
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDateTime = requireFuture(appointmentDateTime);
        this.reason = requireNotBlank(reason, "reason");
        this.status = AppointmentStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public void confirm() {
        requireStatus(AppointmentStatus.PENDING);
        status = AppointmentStatus.CONFIRMED;
    }

    public void cancel(String reason) {
        requireStatus(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);
        this.cancellationReason = requireNotBlank(reason, "cancellation reason");
        status = AppointmentStatus.CANCELLED;
    }

    public void complete() {
        requireStatus(AppointmentStatus.CONFIRMED);
        status = AppointmentStatus.COMPLETED;
    }

    public void markAsNoShow() {
        requireStatus(AppointmentStatus.CONFIRMED);
        status = AppointmentStatus.NO_SHOW;
    }

    /** ثبت عدم حضور به‌همراه دلیل (مثلاً ثبت خودکار هنگام خروج پزشک). */
    public void markAsNoShow(String reason) {
        markAsNoShow();
        if (reason != null && !reason.isBlank()) {
            this.cancellationReason = reason.trim();
        }
    }

    public void reschedule(LocalDateTime newDateTime) {
        requireStatus(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);
        this.appointmentDateTime = requireFuture(newDateTime);
    }

    private void requireStatus(AppointmentStatus... allowed) {
        if (!Arrays.asList(allowed).contains(status)) {
            throw new IllegalStateException(
                    "operation not allowed when status is " + status);
        }
    }

    private static LocalDateTime requireFuture(LocalDateTime dateTime) {
        if (dateTime == null || !dateTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("appointment time must be in the future");
        }
        return dateTime;
    }

    private static String requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public LocalDateTime getAppointmentDateTime() { return appointmentDateTime; }
    public AppointmentStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCancellationReason() { return cancellationReason; }

    @Override
    public String toString() {
        return "Appointment{id=" + id + ", time=" + appointmentDateTime + ", status=" + status + "}";
    }
}