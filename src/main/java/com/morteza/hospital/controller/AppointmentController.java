package com.morteza.hospital.controller;

import com.morteza.hospital.dto.AppointmentDTO;
import com.morteza.hospital.dto.AppointmentRequestDTO;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.AppointmentConflictException;
import com.morteza.hospital.mapper.AppointmentMapper;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.service.AppointmentService;
import com.morteza.hospital.service.DoctorService;
import com.morteza.hospital.service.PatientService;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
                                   @AuthenticationPrincipal CustomUserDetails me,
                                   Model model) {
                // پزشک فقط نوبت‌های خودش را می‌بیند؛ فیلترها برای او نادیده گرفته می‌شوند
        boolean doctorScope = me != null && me.getRole() == UserRole.DOCTOR;
        if (doctorScope) {
            if (me.getDoctorId() == null) {
                model.addAttribute("appointmentsPage", new PageImpl<>(List.of()));
                model.addAttribute("doctorId", null);
                model.addAttribute("patientId", null);
                model.addAttribute("doctorScope", true);
                model.addAttribute("errorMessage", "حساب شما به هیچ پزشکی متصل نیست.");
                return "appointments/list";
            }
            doctorId = me.getDoctorId();
            patientId = null;
        }
        Page<AppointmentDTO> appointments;
        if (doctorId != null) {
            appointments = toPage(appointmentService.getDoctorAppointments(doctorId));
        } else if (patientId != null) {
            appointments = toPage(appointmentService.getPatientAppointments(patientId));
        } else {
            PageRequest pageable = PageRequest.of(
                    Math.max(page, 0),
                    Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                    Sort.by(Sort.Direction.ASC, "appointmentDateTime"));            appointments = appointmentService.getAllAppointments(pageable).map(appointmentMapper::toDto);
        }
        model.addAttribute("appointmentsPage", appointments);
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("patientId", patientId);
        model.addAttribute("doctorScope", doctorScope);
        return "appointments/list";
    }

        @GetMapping("/{id}")
    @PreAuthorize(STAFF)
    public String showAppointmentDetails(@PathVariable Long id,
                                         @AuthenticationPrincipal CustomUserDetails me,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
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
    public String completeAppointment(@PathVariable Long id, RedirectAttributes redirectAttributes,@AuthenticationPrincipal CustomUserDetails me) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
        return runAction(id, redirectAttributes, "ملاقات تکمیل شد.",
                () -> appointmentService.completeAppointment(id));
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize(STAFF)
    public String markAsNoShow(@PathVariable Long id, RedirectAttributes redirectAttributes,@AuthenticationPrincipal CustomUserDetails me) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
        return runAction(id, redirectAttributes, "عدم مراجعه‌ی بیمار ثبت شد.",
                () -> appointmentService.markAsNoShow(id));
    }

    // ---------- کمکی ----------

        /**
     * برای نقش پزشک فقط نوبتِ خودش مجاز است؛ در غیر این صورت ریدایرکت به فهرست با پیام خطا.
     * @return null اگر مجاز باشد، وگرنه مسیر ریدایرکت
     */
    private String forbidIfNotOwnAppointment(Long id, CustomUserDetails me, RedirectAttributes ra) {
        if (me == null || me.getRole() != UserRole.DOCTOR) {
            return null;
        }
        Long own = me.getDoctorId();
        Long owner = appointmentService.getAppointmentById(id).getDoctor().getId();
        if (own == null || !own.equals(owner)) {
            ra.addFlashAttribute("errorMessage", "شما فقط به نوبت‌های خودتان دسترسی دارید.");
            return "redirect:/appointments";
        }
        return null;
    }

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