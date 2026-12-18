package com.morteza.hospital.service;

import com.morteza.hospital.dto.AppointmentRequestDTO;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.entity.DoctorSchedule;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.AppointmentConflictException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AppointmentRepository;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.DoctorScheduleRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class AppointmentService {

    /** فقط این وضعیت‌ها زمان پزشک و بیمار را اشغال می‌کنند. */
    private static final Set<AppointmentStatus> BLOCKING_STATUSES =
            EnumSet.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final ChargingService chargingService;
    private final Duration slotDuration;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              DoctorScheduleRepository doctorScheduleRepository,
                              ChargingService chargingService,
                              @Value("${hospital.appointment.slot-minutes:15}") long slotMinutes) {
        if (slotMinutes <= 0) {
            throw new IllegalArgumentException("slot-minutes must be positive");
        }
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.chargingService = chargingService;
        this.slotDuration = Duration.ofMinutes(slotMinutes);
    }

    // ---------- ثبت نوبت ----------

    @Transactional
    public Appointment bookAppointment(AppointmentRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        // ترتیب قفل همیشه «بیمار، بعد پزشک» است تا Deadlock پیش نیاید
        Patient patient = lockPatient(request.patientId());
        Doctor doctor = lockDoctor(request.doctorId());

        if (!patient.isActive()) {
            throw new IllegalStateException("patient is not active");
        }
        if (!doctor.isActive()) {
            throw new IllegalStateException("doctor is not active");
        }

        // سازنده زمان (آینده بودن) و علت مراجعه را اعتبارسنجی می‌کند
        Appointment appointment = new Appointment(
                patient, doctor, request.appointmentDateTime(), request.reason());

        ensureSlotAvailable(patient.getId(), doctor.getId(),
                appointment.getAppointmentDateTime(), null);
        Appointment saved = appointmentRepository.save(appointment);
        // ثبت نوبت ⇒ هزینه‌ی ویزیت با تعرفه‌ی پایه روی صورت‌حسابِ باز بیمار
        chargingService.chargeAppointment(saved);
        return saved;
    }

    // ---------- جست‌وجو ----------

    public Appointment getAppointmentById(Long id) {
        return appointmentRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", id));
    }

    public List<Appointment> getPatientAppointments(Long patientId) {
        if (!patientRepository.existsById(Ids.require(patientId, "patientId"))) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return appointmentRepository.findByPatientId(patientId);
    }

    public List<Appointment> getDoctorAppointments(Long doctorId) {
        if (!doctorRepository.existsById(Ids.require(doctorId, "doctorId"))) {
            throw new ResourceNotFoundException("Doctor", doctorId);
        }
        return appointmentRepository.findByDoctorId(doctorId);
    }

    public Page<Appointment> getAllAppointments(Pageable pageable) {
        return appointmentRepository.findAll(pageable);
    }

    /**
     * جست‌وجوی نوبت‌ها برای صفحه‌ی فهرست: در صورت داشتن doctorId یا patientId همان فیلتر اعمال می‌شود
     * (doctorId نسبت به patientId اولویت دارد)، وگرنه همه‌ی نوبت‌ها. فیلترِ وضعیت‌ها الزامی است.
     */
    public Page<Appointment> searchAppointments(Long doctorId, Long patientId,
                                                Collection<AppointmentStatus> statuses,
                                                Pageable pageable) {
        return searchAppointments(doctorId, patientId, null, statuses, pageable);
    }

    /** مانند حالت ساده؛ با پارامتر departmentId فقط نوبت‌های پزشکان آن بخش دیده می‌شوند. */
    public Page<Appointment> searchAppointments(Long doctorId, Long patientId, Long departmentId,
                                                Collection<AppointmentStatus> statuses,
                                                Pageable pageable) {
        if (statuses == null || statuses.isEmpty()) {
            return Page.empty(pageable);
        }
        if (doctorId != null) {
            Ids.require(doctorId, "doctorId");
            if (!doctorRepository.existsById(doctorId)) {
                throw new ResourceNotFoundException("Doctor", doctorId);
            }
            return appointmentRepository.findByDoctorIdAndStatusIn(doctorId, statuses, pageable);
        }
        if (patientId != null) {
            Ids.require(patientId, "patientId");
            if (!patientRepository.existsById(patientId)) {
                throw new ResourceNotFoundException("Patient", patientId);
            }
            if (departmentId != null) {
                return appointmentRepository
                        .findByPatientIdAndDoctor_Department_IdAndStatusIn(patientId, departmentId, statuses, pageable);
            }
            return appointmentRepository.findByPatientIdAndStatusIn(patientId, statuses, pageable);
        }
        if (departmentId != null) {
            return appointmentRepository.findByDoctor_Department_IdAndStatusIn(departmentId, statuses, pageable);
        }
        return appointmentRepository.findByStatusIn(statuses, pageable);
    }

        /**
     * ثبت خودکار «عدم حضور بیمار» برای نوبت‌های امروزِ پزشک:
     * فقط نوبت‌های CONFIRMED که زمانشان در شیفت امروز گذشته باشد و فقط پس از پایان شیفت.
     * دلیل ثبت در cancellationReason ذخیره می‌شود.
     * @return تعداد نوبت‌های ثبت‌شده
     */
    @Transactional
    public int autoNoShowShiftAppointments(Long doctorId) {
        Ids.require(doctorId, "doctorId");
        LocalDate today = LocalDate.now();
        List<DoctorSchedule> todays = doctorScheduleRepository.findByDoctorIdAndActiveTrue(doctorId).stream()
                .filter(s -> !today.isBefore(s.getValidFrom())
                        && (s.getValidUntil() == null || !today.isAfter(s.getValidUntil()))
                        && s.getDayOfWeek() == today.getDayOfWeek())
                .toList();
        if (todays.isEmpty()) {
            return 0;
        }
        LocalTime shiftStart = todays.stream().map(DoctorSchedule::getStartTime)
                .min(Comparator.naturalOrder()).orElseThrow();
        LocalTime shiftEnd = todays.stream().map(DoctorSchedule::getEndTime)
                .max(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(LocalDateTime.of(today, shiftEnd))) {
            return 0;
        }
        LocalDateTime from = LocalDateTime.of(today, shiftStart);
        LocalDateTime until = LocalDateTime.of(today, shiftEnd);
        List<Appointment> missed = appointmentRepository.findByDoctorIdAndStatusInAndAppointmentDateTimeBetween(
                doctorId, List.of(AppointmentStatus.CONFIRMED), from, until);
        for (Appointment a : missed) {
            a.markAsNoShow("ثبت خودکار هنگام خروج پزشک: بیمار بدون ویزیت");
        }
        return missed.size();
    }

    // ---------- تغییر وضعیت ----------

    @Transactional
    public Appointment confirmAppointment(Long id) {
        Appointment appointment = getAppointmentById(id);
        appointment.confirm();
        return appointment;
    }

    @Transactional
    public Appointment cancelAppointment(Long id, String reason) {
        Appointment appointment = getAppointmentById(id);
        appointment.cancel(reason);
        return appointment;
    }

    @Transactional
    public Appointment completeAppointment(Long id) {
        Appointment appointment = getAppointmentById(id);
        appointment.complete();
        return appointment;
    }

    @Transactional
    public Appointment markAsNoShow(Long id) {
        Appointment appointment = getAppointmentById(id);
        if (appointment.getAppointmentDateTime().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("appointment time has not passed yet");
        }
        appointment.markAsNoShow();
        return appointment;
    }

    @Transactional
    public Appointment rescheduleAppointment(Long id, LocalDateTime newDateTime) {
        Appointment appointment = getAppointmentById(id);
        Long patientId = appointment.getPatient().getId();

        lockPatient(patientId);
        Doctor doctor = lockDoctor(appointment.getDoctor().getId());
        if (!doctor.isActive()) {
            throw new IllegalStateException("doctor is not active");
        }

        // وضعیت و آینده بودن زمان را Entity بررسی می‌کند؛ اگر کنترل‌های بعدی خطا بدهند،
        // استثنا تراکنش را rollback می‌کند و تغییر ذخیره نمی‌شود.
        appointment.reschedule(newDateTime);
        ensureSlotAvailable(patientId, doctor.getId(), appointment.getAppointmentDateTime(), id);
        return appointment;
    }

    // ---------- دسترس‌پذیری ----------

    public boolean isDoctorAvailable(Long doctorId, LocalDateTime dateTime) {
        if (dateTime == null) {
            throw new IllegalArgumentException("dateTime must not be null");
        }
        Doctor doctor = doctorRepository.findById(Ids.require(doctorId, "doctorId"))
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));
        return doctor.isActive()
                && isWithinWorkingHours(doctorId, dateTime)
                && !hasDoctorConflict(doctorId, dateTime, null);
    }

    // ---------- کنترل‌های داخلی ----------

    private void ensureSlotAvailable(Long patientId, Long doctorId,
                                     LocalDateTime time, Long excludeAppointmentId) {
        if (!isWithinWorkingHours(doctorId, time)) {
            throw new IllegalArgumentException("the requested time is outside the doctor's working hours");
        }
        if (hasDoctorConflict(doctorId, time, excludeAppointmentId)) {
            throw new AppointmentConflictException("the doctor already has an appointment at this time");
        }
        if (hasPatientConflict(patientId, time, excludeAppointmentId)) {
            throw new AppointmentConflictException("the patient already has an appointment at this time");
        }
    }

    /** کل بازه‌ی نوبت (نه فقط شروع) باید داخل یک برنامه‌ی کاری فعال بیفتد. */
    private boolean isWithinWorkingHours(Long doctorId, LocalDateTime start) {
        LocalDateTime lastInstant = start.plus(slotDuration).minusNanos(1);
        return doctorScheduleRepository.findByDoctorIdAndActiveTrue(doctorId).stream()
                .anyMatch(s -> s.isAvailableAt(start) && s.isAvailableAt(lastInstant));
    }

    private boolean hasDoctorConflict(Long doctorId, LocalDateTime time, Long excludeId) {
        return anyOverlap(appointmentRepository
                .findByDoctorIdAndStatusInAndAppointmentDateTimeBetween(
                        doctorId, BLOCKING_STATUSES, time.minus(slotDuration), time.plus(slotDuration)),
                time, excludeId);
    }

    private boolean hasPatientConflict(Long patientId, LocalDateTime time, Long excludeId) {
        return anyOverlap(appointmentRepository
                .findByPatientIdAndStatusInAndAppointmentDateTimeBetween(
                        patientId, BLOCKING_STATUSES, time.minus(slotDuration), time.plus(slotDuration)),
                time, excludeId);
    }

    /** دو نوبت وقتی هم‌پوشانی دارند که فاصله‌ی شروعشان کمتر از مدت نوبت باشد. */
    private boolean anyOverlap(List<Appointment> candidates, LocalDateTime time, Long excludeId) {
        return candidates.stream()
                .filter(a -> !a.getId().equals(excludeId))
                .anyMatch(a -> Duration.between(a.getAppointmentDateTime(), time)
                        .abs().compareTo(slotDuration) < 0);
    }

    private Patient lockPatient(Long id) {
        return patientRepository.findWithLockById(Ids.require(id, "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }

    private Doctor lockDoctor(Long id) {
        return doctorRepository.findWithLockById(Ids.require(id, "doctorId"))
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }
}