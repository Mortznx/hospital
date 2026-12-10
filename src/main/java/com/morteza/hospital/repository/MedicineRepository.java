package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    List<Medicine> findByActiveTrue();

    /** برای چاپ نسخه: قفل نوشتاری تا دو چاپ هم‌زمان موجودی را دو بار کم نکنند. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medicine m where m.id = :id")
    Optional<Medicine> findByIdForLocking(@Param("id") Long id);

    List<Medicine> findByActiveTrueAndNameContainingIgnoreCase(String name);

    List<Medicine> findByNameContainingIgnoreCase(String name);

    boolean existsByName(String name);
}