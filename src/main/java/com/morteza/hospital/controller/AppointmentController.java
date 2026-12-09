package com.morteza.hospital.controller;

import com.morteza.hospital.dto.AppointmentDTO;
import com.morteza.hospital.dto.AppointmentRequestDTO;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.exception.AppointmentConflictException;
import com.morteza.hospital.mapper.AppointmentMapper;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.service.AppointmentService;
import com.morteza.hospital.service.DoctorService;
import com.morteza.hospital.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/appointments")
public class AppointmentController {

    /** مشاهده و ثبت وضعیت ملاقات */
    private static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR')";
    /** ثبت، تأیید، لغو و جابه‌جایی نوبت */
    private static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private static final int MAX_PAGE_SIZE = 100;

    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentMapper appointmentMapper;
    private final PatientMapper patientMapper;
    private final DoctorMapper doctorMapper;

    public AppointmentController(AppointmentService appointmentService,
                                 PatientService patientService,
                                 DoctorService doctorService,
                                 AppointmentMapper appointmentMapper,
                                 PatientMapper patientMapper,
                                 DoctorMapper doctorMapper) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentMapper = appointmentMapper;
        this.patientMapper = patientMapper;
        this.doctorMapper = doctorMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    @PreAuthorize(STAFF)
    public String listAppointments(@RequestParam(required = false) Long doctorId,
                                   @RequestParam(required = false) Long patientId,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size,
                                   Model model) {
        Page<AppointmentDTO> appointments;
        if (doctorId != null) {
            appointments = toPage(appointmentService.getDoctorAppointments(doctorId));
        } else if (patientId != null) {
            appointments = toPage(appointmentService.getPatientAppointments(patientId));
        } else {
            PageRequest pageable = PageRequest.of(
                    Math.max(page, 0),
                    Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                    Sort.by(Sort.Direction.DESC, "appointmentDateTime"));
            appointments = appointmentService.getAllAppointments(pageable).map(appointmentMapper::toDto);
        }
        model.addAttribute("appointmentsPage", appointments);
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("patientId", patientId);
        return "appointments/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize(STAFF)
    public String showAppointmentDetails(@PathVariable Long id, Model model) {
        model.addAttribute("appointment", appointmentMapper.toDto(appointmentService.getAppointmentById(id)));
        return "appointments/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(FRONT_DESK)
    public String showCreateAppointmentForm(@RequestParam(required = false) Long patientId,
                                            @RequestParam(required = false) Long doctorId,
                                            Model model,
                                            RedirectAttributes redirectAttributes) {
        if (patientId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای ثبت نوبت ابتدا بیمار را از فهرست انتخاب کنید.");
            return "redirect:/patients";
        }
        model.addAttribute("appointment", new AppointmentRequestDTO(patientId, doctorId, null, null));
        populateCreateForm(model, patientId);
        return "appointments/form";
    }

    @PostMapping
    @PreAuthorize(FRONT_DESK)
    public String createAppointment(@Valid @ModelAttribute("appointment") AppointmentRequestDTO dto,
                                    BindingResult result,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Appointment saved = appointmentService.bookAppointment(dto);
                redirectAttributes.addFlashAttribute("successMessage", "نوبت با موفقیت ثبت شد.");
                return "redirect:/appointments/" + saved.getId();
            } catch (AppointmentConflictException | IllegalArgumentException | IllegalStateException e) {
                // تداخل زمانی، خارج از ساعات کاری، پزشک یا بیمار غیرفعال
                result.reject("appointment.invalid", e.getMessage());
            }
        }
        populateCreateForm(model, dto.patientId());
        return "appointments/form";
    }

    // ---------- تغییر وضعیت ----------

    @PostMapping("/{id}/confirm")
    @PreAuthorize(FRONT_DESK)
    public String confirmAppointment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "نوبت تأیید شد.",
                () -> appointmentService.confirmAppointment(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize(FRONT_DESK)
    public String cancelAppointment(@PathVariable Long id,
                                    @RequestParam String reason,
                                    RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "نوبت لغو شد.",
                () -> appointmentService.cancelAppointment(id, reason));
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize(FRONT_DESK)
    public String rescheduleAppointment(@PathVariable Long id,
                                        @RequestParam LocalDateTime newDateTime,
                                        RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "زمان نوبت تغییر کرد.",
                () -> appointmentService.rescheduleAppointment(id, newDateTime));
    }

    /** اضافه‌ی من: سرویس این دو را دارد و بدون آن‌ها هیچ نوبتی تکمیل یا «عدم مراجعه» نمی‌شد. */
    @PostMapping("/{id}/complete")
    @PreAuthorize(STAFF)
    public String completeAppointment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "ملاقات تکمیل شد.",
                () -> appointmentService.completeAppointment(id));
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize(STAFF)
    public String markAsNoShow(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "عدم مراجعه‌ی بیمار ثبت شد.",
                () -> appointmentService.markAsNoShow(id));
    }

    // ---------- کمکی ----------

    /** الگوی مشترک: اجرای عملیات، پیام موفقیت یا خطا، و بازگشت به صفحه‌ی جزئیات (DRY). */
    private String runAction(Long id, RedirectAttributes redirectAttributes,
                             String successMessage, Runnable action) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", successMessage);
        } catch (AppointmentConflictException | IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments/" + id;
    }

    private void populateCreateForm(Model model, Long patientId) {
        if (patientId != null) {
            model.addAttribute("selectedPatient",
                    patientMapper.toDto(patientService.getPatientById(patientId)));
        }
        model.addAttribute("doctors", doctorService.getActiveDoctors().stream()
                .map(doctorMapper::toDto)
                .toList());
    }

    private Page<AppointmentDTO> toPage(List<Appointment> appointments) {
        return new PageImpl<>(appointments.stream()
                .map(appointmentMapper::toDto)
                .sorted(Comparator.comparing(AppointmentDTO::appointmentDateTime).reversed())
                .toList());
    }
}