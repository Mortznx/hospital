package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.enums.BedStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BedRepository extends JpaRepository<Bed, Long> {

    boolean existsByRoomIdAndBedNumber(Long roomId, String bedNumber);
    
    long countByRoomIdAndStatus(Long roomId, BedStatus status);

    long countByStatus(BedStatus status);

    List<Bed> findByStatus(BedStatus status);

    @Query("select count(b) from Bed b where b.room.department.id = :departmentId and b.status = :status")
    long countByDepartmentIdAndStatus(@Param("departmentId") Long departmentId,
                                      @Param("status") BedStatus status);

    @EntityGraph(attributePaths = "room")
    List<Bed> findByRoomId(Long roomId);

    /**
     * ظرفیت تخت‌های هر بخش به تفکیک وضعیت (برای پنل داشبورد)؛ همه‌ی بخش‌ها با یک کوئری.
     */
    @Query("""
            select b.room.department.id as departmentId,
                   b.status as status,
                   count(b) as total
            from Bed b
            group by b.room.department.id, b.status
            """)
    List<DepartmentBedStatusCount> countByDepartmentAndStatus();

    @Override
    @EntityGraph(attributePaths = "room")
    List<Bed> findAll();

    /** یک ردیف از شمارش «بخش × وضعیت». */
    interface DepartmentBedStatusCount {
        Long getDepartmentId();

        BedStatus getStatus();

        long getTotal();
    }
}