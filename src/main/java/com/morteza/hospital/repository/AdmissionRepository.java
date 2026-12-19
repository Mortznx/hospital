package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.enums.AdmissionStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {

    @Query("select count(a) from Admission a where a.admissionDate >= :start and a.admissionDate < :end")
    long countAdmittedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("select count(a) from Admission a where a.dischargeDate >= :start and a.dischargeDate < :end")
    long countDischargedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    boolean existsByPatientIdAndStatus(Long patientId, AdmissionStatus status);

    /** آیا این پرستار، پرستارِ مسئولِ بستریِ (فعال) این بیمار است؟ مبنای دامنه‌ی دسترسی پرستار. */
    boolean existsByPatientIdAndNurseIdAndStatus(Long patientId, Long nurseId, AdmissionStatus status);

    /** بستری‌های فعالِ یک پرستار (صفحه‌ی «بستری‌ها» وقتی کاربر پرستار است). */
    @EntityGraph(attributePaths = {"patient", "bed", "bed.room"})
    List<Admission> findByNurseIdAndStatus(Long nurseId, AdmissionStatus status);

    @EntityGraph(attributePaths = {"patient", "bed", "bed.room"})
    List<Admission> findByPatientId(Long patientId);
    
    @EntityGraph(attributePaths = {"patient", "bed", "bed.room"})
    List<Admission> findByStatus(AdmissionStatus status);

    long countByStatus(AdmissionStatus status);

    long countByStatusAndBed_Room_Department_Id(AdmissionStatus status, Long departmentId);

    @EntityGraph(attributePaths = {"patient", "bed", "bed.room"})
    Optional<Admission> findByBedIdAndStatus(Long bedId, AdmissionStatus status);

    /**
     * تخت‌های اشغال‌شده‌ی هر بخش در یک لحظه‌ی مشخص در گذشته (برای مقایسه‌ی «نسبت به دیروز»).
     * یک بستری در لحظه‌ی t اشغال‌کننده است اگر تاریخ بستری پیش از t و تاریخ ترخیص پس از t (یا خالی) باشد.
     */
    @Query("""
            select a.bed.room.department.id as departmentId, count(distinct a.bed.id) as total
            from Admission a
            where a.admissionDate < :instant
              and (a.dischargeDate is null or a.dischargeDate >= :instant)
            group by a.bed.room.department.id
            """)
    List<DepartmentBedCount> countOccupiedBedsByDepartmentAt(@Param("instant") LocalDateTime instant);

    /** یک ردیف از شمارش «تخت اشغال‌شده‌ی هر بخش». */
    interface DepartmentBedCount {
        Long getDepartmentId();

        long getTotal();
    }

    /**
     * همه‌ی بستری‌های فعالِ یک بیمار، جدیدترین اول (برای ترخیص از روی صورت‌حساب).
     * List است نه Optional: اگر داده‌ی قدیمی چند بستری فعال برای یک بیمار داشته باشد،
     * خواندن با Optional خطای «نتیجه‌ی چندگانه» می‌داد.
     */
    List<Admission> findByPatientIdAndStatusOrderByAdmissionDateDesc(Long patientId,
                                                                     AdmissionStatus status);

    @EntityGraph(attributePaths = {"patient", "bed", "bed.room"})
    @Query("select a from Admission a where a.bed.id in :bedIds and a.status = :status")
    List<Admission> findByBedIdInAndStatus(@Param("bedIds") Collection<Long> bedIds,
                                           @Param("status") AdmissionStatus status);
}