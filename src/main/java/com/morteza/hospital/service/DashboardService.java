package com.morteza.hospital.service;

import com.morteza.hospital.dto.BedOccupancyDTO;
import com.morteza.hospital.dto.DashboardDTO;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.enums.BedStatus;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.AppointmentRepository;
import com.morteza.hospital.repository.BedRepository;
import com.morteza.hospital.repository.DepartmentRepository;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.PatientRepository;
import com.morteza.hospital.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final BedRepository bedRepository;
    private final PaymentRepository paymentRepository;
    private final DepartmentRepository departmentRepository;

    public DashboardService(PatientRepository patientRepository,
                            DoctorRepository doctorRepository,
                            AppointmentRepository appointmentRepository,
                            AdmissionRepository admissionRepository,
                            BedRepository bedRepository,
                            PaymentRepository paymentRepository,
                            DepartmentRepository departmentRepository) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.admissionRepository = admissionRepository;
        this.bedRepository = bedRepository;
        this.paymentRepository = paymentRepository;
        this.departmentRepository = departmentRepository;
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

    /**
     * پنل «ظرفیت تخت‌های بخش‌ها»: برای هر بخشِ فعال، تعداد تخت‌ها به تفکیک وضعیت،
     * درصد اشغال و همان درصد در ابتدای امروز (= پایان دیروز) برای مقایسه.
     *
     * @param departmentId فقط همان بخش (حساب پذیرشِ متصل به بخش)؛ null یعنی همه‌ی بخش‌های فعال
     */
    public List<BedOccupancyDTO> getBedOccupancy(Long departmentId) {
        List<Department> departments = departmentId == null
                ? departmentRepository.findByActiveTrue()
                : List.of(departmentRepository.findById(departmentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId)));

        // شمارش تخت‌ها با یک کوئری برای همه‌ی بخش‌ها: [کل، اشغال، آزاد، تعمیر]
        Map<Long, long[]> countsByDepartment = new HashMap<>();
        for (BedRepository.DepartmentBedStatusCount row : bedRepository.countByDepartmentAndStatus()) {
            if (row.getDepartmentId() == null) {
                continue;
            }
            long[] counts = countsByDepartment.computeIfAbsent(row.getDepartmentId(), key -> new long[4]);
            counts[0] += row.getTotal();
            switch (row.getStatus()) {
                case OCCUPIED -> counts[1] += row.getTotal();
                case AVAILABLE -> counts[2] += row.getTotal();
                case MAINTENANCE -> counts[3] += row.getTotal();
            }
        }

        // وضعیت اشغال در لحظه‌ی شروع امروز = پایان دیروز
        Map<Long, Long> occupiedAtStartOfToday = new HashMap<>();
        admissionRepository.countOccupiedBedsByDepartmentAt(LocalDate.now().atStartOfDay())
                .forEach(row -> occupiedAtStartOfToday.put(row.getDepartmentId(), row.getTotal()));

        List<BedOccupancyDTO> panels = new ArrayList<>();
        for (Department department : departments) {
            long[] counts = countsByDepartment.getOrDefault(department.getId(), new long[4]);
            long total = counts[0];
            long occupied = counts[1];
            Integer yesterdayPercent = total == 0
                    ? null
                    : percent(occupiedAtStartOfToday.getOrDefault(department.getId(), 0L), total);
            panels.add(new BedOccupancyDTO(department.getId(), department.getName(), total, occupied,
                    counts[2], counts[3], percent(occupied, total), yesterdayPercent));
        }
        // پرتر از همه اول: بخشی که ظرفیتش بحرانی است بالای صفحه دیده شود
        panels.sort(Comparator.comparingInt(BedOccupancyDTO::occupancyPercent).reversed()
                .thenComparing(BedOccupancyDTO::departmentName));
        return panels;
    }

    private static int percent(long part, long total) {
        return total <= 0 ? 0 : (int) Math.round(part * 100.0 / total);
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
