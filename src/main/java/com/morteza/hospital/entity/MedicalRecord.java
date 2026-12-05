package com.morteza.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * پرونده پزشکی یک مراجعه. حذف ندارد؛ فقط فیلدهای بالینی قابل ویرایش‌اند.
 */
@Entity
@Table(name = "medical_records")
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false, updatable = false)
    private Doctor doctor;

    /** اختیاری؛ هر نوبت حداکثر یک پرونده دارد. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id", unique = true, updatable = false)
    private Appointment appointment;

    @Column(name = "visit_date", nullable = false, updatable = false)
    private LocalDateTime visitDate;

    @Column(columnDefinition = "TEXT")
    private String symptoms;

    @Column(name = "medical_history", columnDefinition = "TEXT")
    private String medicalHistory;

    @Column(columnDefinition = "TEXT")
    private String diagnosis;

    @Column(name = "doctor_notes", columnDefinition = "TEXT")
    private String doctorNotes;

    /** الزامی برای JPA */
    protected MedicalRecord() {
    }

    public MedicalRecord(Patient patient, Doctor doctor, Appointment appointment,
                         LocalDateTime visitDate, String symptoms, String medicalHistory) {
        if (patient == null || doctor == null || visitDate == null) {
            throw new IllegalArgumentException("patient, doctor and visitDate must not be null");
        }
        if (appointment != null
                && (!appointment.getPatient().equals(patient)
                    || !appointment.getDoctor().equals(doctor))) {
            throw new IllegalArgumentException("appointment does not match patient/doctor");
        }
        this.patient = patient;
        this.doctor = doctor;
        this.appointment = appointment;
        this.visitDate = visitDate;
        this.symptoms = symptoms;
        this.medicalHistory = medicalHistory;
    }

    // ---------- منطق دامنه ----------

    public void updateDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public void updateNotes(String notes) {
        this.doctorNotes = notes;
    }

    public void updateSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public Appointment getAppointment() { return appointment; }
    public LocalDateTime getVisitDate() { return visitDate; }
    public String getSymptoms() { return symptoms; }
    public String getMedicalHistory() { return medicalHistory; }
    public String getDiagnosis() { return diagnosis; }
    public String getDoctorNotes() { return doctorNotes; }

    @Override
    public String toString() {
        return "MedicalRecord{id=" + id + ", visitDate=" + visitDate + "}";
    }
}