package com.morteza.hospital.controller;

import com.morteza.hospital.dto.DoctorScheduleForm;
import com.morteza.hospital.dto.DoctorScheduleResponseDTO;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.DoctorScheduleMapper;
import com.morteza.hospital.service.DoctorScheduleService;
import com.morteza.hospital.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;

import static java.time.DayOfWeek.*;

@Controller
@RequestMapping("/doctors/{doctorId}/schedules")
public class DoctorScheduleController {

    private static final String CAN_MODIFY = "hasRole('ADMIN')";
    /** Iranian week order. */
    private static final List<DayOfWeek> WEEK =
            List.of(SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY);

    private final DoctorScheduleService scheduleService;
    private final DoctorService doctorService;
    private final DoctorScheduleMapper scheduleMapper;
    private final DoctorMapper doctorMapper;

    public DoctorScheduleController(DoctorScheduleService scheduleService, DoctorService doctorService,
                                    DoctorScheduleMapper scheduleMapper, DoctorMapper doctorMapper) {
        this.scheduleService = scheduleService;
        this.doctorService = doctorService;
        this.scheduleMapper = scheduleMapper;
        this.doctorMapper = doctorMapper;
    }

    @GetMapping
    public String list(@PathVariable Long doctorId, Model model) {
        model.addAttribute("form", DoctorScheduleForm.empty());
        populate(model, doctorId);
        return "doctor-schedules/list";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String create(@PathVariable Long doctorId,
                         @Valid @ModelAttribute("form") DoctorScheduleForm form,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                int count = scheduleService.addSchedules(doctorId, form);
                ra.addFlashAttribute("successMessage", count + " برنامه‌ی کاری ثبت شد.");
                return "redirect:/doctors/" + doctorId + "/schedules";
            } catch (BusinessRuleException | IllegalArgumentException | IllegalStateException e) {
                result.reject("schedule.invalid", e.getMessage());
            }
        }
        populate(model, doctorId);
        return "doctor-schedules/list";
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize(CAN_MODIFY)
    public String deactivate(@PathVariable Long doctorId, @PathVariable Long id, RedirectAttributes ra) {
        scheduleService.deactivate(doctorId, id);
        ra.addFlashAttribute("successMessage", "برنامه غیرفعال شد.");
        return "redirect:/doctors/" + doctorId + "/schedules";
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize(CAN_MODIFY)
    public String delete(@PathVariable Long doctorId, @PathVariable Long id, RedirectAttributes ra) {
        scheduleService.delete(doctorId, id);
        ra.addFlashAttribute("successMessage", "برنامه حذف شد.");
        return "redirect:/doctors/" + doctorId + "/schedules";
    }

    private void populate(Model model, Long doctorId) {
        model.addAttribute("doctor", doctorMapper.toDto(doctorService.getDoctorById(doctorId)));
        List<DoctorScheduleResponseDTO> schedules = scheduleService.getSchedules(doctorId).stream()
                .map(scheduleMapper::toResponse)
                .sorted(Comparator.comparingInt((DoctorScheduleResponseDTO s) -> (s.dayOfWeek().getValue() + 1) % 7)
                        .thenComparing(s -> s.startTime()))
                .toList();
        model.addAttribute("schedules", schedules);
        model.addAttribute("weekDays", WEEK);
    }
}