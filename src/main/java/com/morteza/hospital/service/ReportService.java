package com.morteza.hospital.service;

import com.morteza.hospital.dto.AdmissionReport;
import com.morteza.hospital.dto.AppointmentReport;
import com.morteza.hospital.dto.RevenueReport;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.enums.PaymentMethod;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.AppointmentRepository;
import com.morteza.hospital.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PaymentRepository paymentRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;

    public ReportService(PaymentRepository paymentRepository,
                         AppointmentRepository appointmentRepository,
                         AdmissionRepository admissionRepository) {
        this.paymentRepository = paymentRepository;
        this.appointmentRepository = appointmentRepository;
        this.admissionRepository = admissionRepository;
    }

    public RevenueReport getRevenueReport(LocalDate startDate, LocalDate endDate) {
        Range range = Range.of(startDate, endDate);

        Map<PaymentMethod, BigDecimal> byMethod = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod method : PaymentMethod.values()) {
            byMethod.put(method, BigDecimal.ZERO);
        }
        BigDecimal total = BigDecimal.ZERO;
        long count = 0;
        for (PaymentRepository.MethodTotal row : paymentRepository.summarizeByMethod(range.start(), range.end())) {
            byMethod.put(row.getPaymentMethod(), row.getTotal());
            total = total.add(row.getTotal());
            count += row.getPaymentCount();
        }
        return new RevenueReport(startDate, endDate, total, count, byMethod);
    }

    public AppointmentReport getAppointmentReport(LocalDate startDate, LocalDate endDate) {
        Range range = Range.of(startDate, endDate);

        Map<AppointmentStatus, Long> byStatus = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            byStatus.put(status, 0L);
        }
        long total = 0;
        for (AppointmentRepository.StatusCount row : appointmentRepository.summarizeByStatus(range.start(), range.end())) {
            byStatus.put(row.getStatus(), row.getTotal());
            total += row.getTotal();
        }
        return new AppointmentReport(startDate, endDate, total, byStatus);
    }

    public AdmissionReport getAdmissionReport(LocalDate startDate, LocalDate endDate) {
        Range range = Range.of(startDate, endDate);
        return new AdmissionReport(
                startDate, endDate,
                admissionRepository.countAdmittedBetween(range.start(), range.end()),
                admissionRepository.countDischargedBetween(range.start(), range.end()),
                admissionRepository.countByStatus(AdmissionStatus.ADMITTED)); // تعداد بستری‌های همین حالا
    }

    /** بازه‌ی نیمه‌باز [start, end): تاریخ پایان کامل (تا آخر روز) حساب می‌شود. */
    private record Range(LocalDateTime start, LocalDateTime end) {

        static Range of(LocalDate startDate, LocalDate endDate) {
            if (startDate == null || endDate == null) {
                throw new IllegalArgumentException("startDate and endDate must not be null");
            }
            if (endDate.isBefore(startDate)) {
                throw new IllegalArgumentException("endDate must not be before startDate");
            }
            return new Range(startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
        }
    }
}