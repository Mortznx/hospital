package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Payment;
import com.morteza.hospital.enums.PaymentMethod;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * عمداً JpaRepository را extend نمی‌کند: پرداخت سند مالی تغییرناپذیر است
 * و delete/deleteAll نباید در دسترس باشد.
 */
public interface PaymentRepository extends Repository<Payment, Long> {

    Payment save(Payment payment);

    Optional<Payment> findById(Long id);

    List<Payment> findByInvoiceId(Long invoiceId);

    boolean existsByTransactionReference(String transactionReference);

    @Query("select sum(p.amount) from Payment p")
    BigDecimal sumAllAmount();   // اگر پرداختی نباشد null برمی‌گرداند

    @Query("""
        select p.paymentMethod as paymentMethod, sum(p.amount) as total, count(p) as paymentCount
        from Payment p
        where p.paymentDate >= :start and p.paymentDate < :end
        group by p.paymentMethod
        """)
    List<MethodTotal> summarizeByMethod(@Param ("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    interface MethodTotal {
        PaymentMethod getPaymentMethod();
        BigDecimal getTotal();
        long getPaymentCount();
    }
}