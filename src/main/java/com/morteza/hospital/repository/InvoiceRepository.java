package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.enums.InvoiceStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findWithLockById(Long id);
    
    @EntityGraph(attributePaths = "patient")
    List<Invoice> findByPatientId(Long patientId);

    /** جدیدترین صورت‌حساب بیمار (تاریخچه؛ شامل تسویه‌شده و لغوشده). */
    @EntityGraph(attributePaths = "patient")
    Optional<Invoice> findFirstByPatientIdOrderByIdDesc(Long patientId);

    /** صورت‌حسابِ بازِ بیمار (DRAFT / ISSUED / PARTIALLY_PAID) — حداکثر یکی. */
    @EntityGraph(attributePaths = "patient")
    Optional<Invoice> findFirstByPatientIdAndStatusInOrderByIdDesc(Long patientId,
                                                                   Collection<InvoiceStatus> statuses);

    @EntityGraph(attributePaths = "patient")
    List<Invoice> findByStatus(InvoiceStatus status);

    @Override
    @EntityGraph(attributePaths = "patient")
    Page<Invoice> findAll(Pageable pageable);
}