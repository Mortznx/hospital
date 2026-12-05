package com.morteza.hospital.service;

import com.morteza.hospital.dto.DoctorScheduleForm;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.entity.DoctorSchedule;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.DoctorScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DoctorScheduleService {

    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorRepository doctorRepository;

    public DoctorScheduleService(DoctorScheduleRepository scheduleRepository,
                                 DoctorRepository doctorRepository) {
        this.scheduleRepository = scheduleRepository;
        this.doctorRepository = doctorRepository;
    }

    public List<DoctorSchedule> getSchedules(Long doctorId) {
        if (!doctorRepository.existsById(Ids.require(doctorId, "doctorId"))) {
            throw new ResourceNotFoundException("Doctor", doctorId);
        }
        return scheduleRepository.findByDoctorId(doctorId);
    }

    /** One schedule per selected day; rejects overlaps with the doctor's active schedules. */
    @Transactional
    public int addSchedules(Long doctorId, DoctorScheduleForm form) {
        Doctor doctor = doctorRepository.findById(Ids.require(doctorId, "doctorId"))
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));
        if (form == null || form.days() == null || form.days().isEmpty()) {
            throw new IllegalArgumentException("حداقل یک روز را انتخاب کنید.");
        }
        List<DoctorSchedule> active = scheduleRepository.findByDoctorIdAndActiveTrue(doctorId);
        List<DoctorSchedule> created = new ArrayList<>();
        for (DayOfWeek day : new LinkedHashSet<>(form.days())) {
            // the entity validates times and dates
            DoctorSchedule schedule = new DoctorSchedule(
                    day, form.startTime(), form.endTime(), form.validFrom(), form.validUntil());
            for (DoctorSchedule other : active) {
                if (overlaps(schedule, other)) {
                    throw new IllegalArgumentException(
                            "برنامه‌ی جدید با یکی از برنامه‌های فعال پزشک در همان روز هم‌پوشانی دارد.");
                }
            }
            created.add(schedule);
        }
        created.forEach(doctor::addWorkSchedule);   // cascade saves them
        return created.size();
    }

    @Transactional
    public void deactivate(Long doctorId, Long scheduleId) {
        findOwned(doctorId, scheduleId).deactivate();
    }

    /** Schedules are not referenced by other records, so deleting is safe. */
    @Transactional
    public void delete(Long doctorId, Long scheduleId) {
        DoctorSchedule schedule = findOwned(doctorId, scheduleId);
        schedule.getDoctor().removeWorkSchedule(schedule);   // orphanRemoval deletes the row
    }

    private DoctorSchedule findOwned(Long doctorId, Long scheduleId) {
        DoctorSchedule schedule = scheduleRepository.findById(Ids.require(scheduleId, "scheduleId"))
                .orElseThrow(() -> new ResourceNotFoundException("DoctorSchedule", scheduleId));
        if (!schedule.getDoctor().getId().equals(doctorId)) {
            throw new ResourceNotFoundException("DoctorSchedule", scheduleId);
        }
        return schedule;
    }

    private static boolean overlaps(DoctorSchedule a, DoctorSchedule b) {
        boolean sameDay = a.getDayOfWeek() == b.getDayOfWeek();
        boolean timesOverlap = a.getStartTime().isBefore(b.getEndTime())
                && b.getStartTime().isBefore(a.getEndTime());
        boolean aEndsBeforeB = a.getValidUntil() != null && a.getValidUntil().isBefore(b.getValidFrom());
        boolean bEndsBeforeA = b.getValidUntil() != null && b.getValidUntil().isBefore(a.getValidFrom());
        return sameDay && timesOverlap && !aEndsBeforeB && !bEndsBeforeA;
    }
}