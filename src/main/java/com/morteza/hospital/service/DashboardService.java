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
        return build(null);
    }

    /** آمار فقط برای یک بخش مشخص (حساب پذیرش متصل به بخش). درآمد صفر برمی‌گرداند (کارت درآمد پنهان است). */
    public DashboardDTO getDepartmentStatistics(Long departmentId) {
        if (departmentId == null) {
            throw new IllegalArgumentException("departmentId must not be null");
        }
        return build(departmentId);
    }

    private DashboardDTO build(Long departmentId) {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        // نوبت‌های لغوشده در شمارش امروز نمی‌آیند
        long todayAppointments = 0;
        if (departmentId == null) {
            for (AppointmentRepository.StatusCount row : appointmentRepository.summarizeByStatus(start, end)) {
                if (row.getStatus() != AppointmentStatus.CANCELLED) {
                    todayAppointments += row.getTotal();
                }
            }
        } else {
            for (AppointmentRepository.StatusCount row : appointmentRepository.summarizeByStatusAndDepartment(start, end, departmentId)) {
                if (row.getStatus() != AppointmentStatus.CANCELLED) {
                    todayAppointments += row.getTotal();
                }
            }
        }

        long patientCount = departmentId == null
                ? patientRepository.countByActiveTrue()
                : patientRepository.countWardPatients(departmentId, AdmissionStatus.ADMITTED);
        long doctorCount = departmentId == null
                ? doctorRepository.countByActiveTrue()
                : doctorRepository.countByActiveTrueAndDepartmentId(departmentId);
        long activeAdmissions = departmentId == null
                ? admissionRepository.countByStatus(AdmissionStatus.ADMITTED)
                : admissionRepository.countByStatusAndBed_Room_Department_Id(AdmissionStatus.ADMITTED, departmentId);
        long availableBeds = departmentId == null
                ? bedRepository.countByStatus(BedStatus.AVAILABLE)
                : bedRepository.countByDepartmentIdAndStatus(departmentId, BedStatus.AVAILABLE);

        BigDecimal revenue = BigDecimal.ZERO;
        if (departmentId == null) {
            BigDecimal total = paymentRepository.sumAllAmount();
            revenue = total != null ? total : BigDecimal.ZERO;
        }

        return new DashboardDTO(patientCount, doctorCount, todayAppointments,
                activeAdmissions, availableBeds, revenue);
    }
}