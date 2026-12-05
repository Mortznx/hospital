package com.morteza.hospital.service;

import com.morteza.hospital.dto.DashboardDTO;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.enums.BedStatus;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.AppointmentRepository;
import com.morteza.hospital.repository.BedRepository;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.PatientRepository;
import com.morteza.hospital.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final BedRepository bedRepository;
    private final PaymentRepository paymentRepository;

    public DashboardService(PatientRepository patientRepository,
                            DoctorRepository doctorRepository,
                            AppointmentRepository appointmentRepository,
                            AdmissionRepository admissionRepository,
                            BedRepository bedRepository,
                            PaymentRepository paymentRepository) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.admissionRepository = admissionRepository;
        this.bedRepository = bedRepository;
        this.paymentRepository = paymentRepository;
    }

    public DashboardDTO getDashboardStatistics() {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        // نوبت‌های لغوشده در شمارش امروز نمی‌آیند
        long todayAppointments = 0;
        for (AppointmentRepository.StatusCount row : appointmentRepository.summarizeByStatus(start, end)) {
            if (row.getStatus() != AppointmentStatus.CANCELLED) {
                todayAppointments += row.getTotal();
            }
        }

        BigDecimal revenue = paymentRepository.sumAllAmount();

        return new DashboardDTO(
                patientRepository.countByActiveTrue(),
                doctorRepository.countByActiveTrue(),
                todayAppointments,
                admissionRepository.countByStatus(AdmissionStatus.ADMITTED),
                bedRepository.countByStatus(BedStatus.AVAILABLE),
                revenue != null ? revenue : BigDecimal.ZERO);
    }
}