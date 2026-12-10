package com.morteza.hospital.controller;

import com.morteza.hospital.dto.AppointmentDTO;
import com.morteza.hospital.dto.AppointmentRequestDTO;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.enums.AppointmentStatus;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.AppointmentConflictException;
import com.morteza.hospital.mapper.AppointmentMapper;
import com.morteza.hospital.mapper.DoctorMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.service.AppointmentService;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.DoctorService;
import com.morteza.hospital.service.PatientService;
import com.morteza.hospital.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
import java.util.List;

@Controller
@RequestMapping("/appointments")
public class AppointmentController {

    /** مشاهده و ثبت وضعیت ملاقات */
    private static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR')";
    /** ثبت، تأیید، لغو و جابه‌جایی نوبت */
    private static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private static final int MAX_SECTION_SIZE = 100;

    private static final List<AppointmentStatus> UNVISITED_STATUSES = List.of(AppointmentStatus.CONFIRMED);
    private static final List<AppointmentStatus> VISITED_STATUSES = List.of(AppointmentStatus.COMPLETED);
    private static final List<AppointmentStatus> OTHER_STATUSES =
            List.of(AppointmentStatus.PENDING, AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW);

    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentMapper appointmentMapper;
    private final PatientMapper patientMapper;
    private final DoctorMapper doctorMapper;
    private final DepartmentService departmentService;

    public AppointmentController(AppointmentService appointmentService,
                                 PatientService patientService,
                                 DoctorService doctorService,
                                 AppointmentMapper appointmentMapper,
                                 PatientMapper patientMapper,
                                 DoctorMapper doctorMapper,
                                 DepartmentService departmentService) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentMapper = appointmentMapper;
        this.patientMapper = patientMapper;
        this.doctorMapper = doctorMapper;
        this.departmentService = departmentService;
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
                                   @RequestParam(required = false) String from,
                                   @RequestParam(defaultValue = "0") int unvisitedPage,
                                   @RequestParam(defaultValue = "0") int visitedPage,
                                   @RequestParam(defaultValue = "0") int otherPage,
                                   @RequestParam(defaultValue = "20") int size,
                                   @AuthenticationPrincipal CustomUserDetails me,
                                   Model model) {
        // پزشک فقط نوبت‌های خودش را می‌بیند؛ فیلترها برای او نادیده گرفته می‌شوند
        boolean doctorScope = me != null && me.getRole() == UserRole.DOCTOR;
        Long scopeDepartmentId = (me != null && me.getRole() == UserRole.RECEPTIONIST) ? me.getDepartmentId() : null;
        if (scopeDepartmentId != null) {
            // حساب پذیرش متصل به بخش: فقط نوبت‌های پزشکان همان بخش (فیلتر پزشک نادیده گرفته می‌شود)
            doctorId = null;
        }
        if (doctorScope) {
            if (me.getDoctorId() == null) {
                model.addAttribute("unvisitedPage", Page.empty());
                model.addAttribute("visitedPage", Page.empty());
                model.addAttribute("otherPage", Page.empty());
                model.addAttribute("doctorId", null);
                model.addAttribute("patientId", null);
                model.addAttribute("doctorScope", true);
                model.addAttribute("from", null);
                model.addAttribute("fromPatients", false);
                model.addAttribute("errorMessage", "حساب شما به هیچ پزشکی متصل نیست.");
                return "appointments/list";
            }
            doctorId = me.getDoctorId();
            patientId = null;
        }
        Page<AppointmentDTO> unvisited = appointmentService
                .searchAppointments(doctorId, patientId, scopeDepartmentId, UNVISITED_STATUSES,
                        sectionPage(unvisitedPage, size))
                .map(appointmentMapper::toDto);
        Page<AppointmentDTO> visited = appointmentService
                .searchAppointments(doctorId, patientId, scopeDepartmentId, VISITED_STATUSES,
                        sectionPage(visitedPage, size))
                .map(appointmentMapper::toDto);
        Page<AppointmentDTO> other = doctorScope
                ? Page.<AppointmentDTO>empty(sectionPage(otherPage, size))
                : appointmentService
                .searchAppointments(doctorId, patientId, scopeDepartmentId, OTHER_STATUSES,
                        sectionPage(otherPage, size))
                .map(appointmentMapper::toDto);
        model.addAttribute("unvisitedPage", unvisited);
        model.addAttribute("visitedPage", visited);
        model.addAttribute("otherPage", other);
        boolean fromPatients = "patients".equals(from) && patientId != null;
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        if (patientId != null) {
            try {
                var filterPatient = patientService.getPatientById(patientId);
                model.addAttribute("filterPatientName", filterPatient.getFirstName() + " " + filterPatient.getLastName());
            } catch (Exception ignored) {
                model.addAttribute("filterPatientName", null);
            }
        }
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("patientId", patientId);
        model.addAttribute("doctorScope", doctorScope);
        if (scopeDepartmentId != null) {
            model.addAttribute("scopeDepartmentName",
                    departmentService.getDepartmentById(scopeDepartmentId).getName());
        }
        return "appointments/list";
    }

        @GetMapping("/{id}")
    @PreAuthorize(STAFF)
    public String showAppointmentDetails(@PathVariable Long id,
                                         @RequestParam(required = false) String from,
                                         @AuthenticationPrincipal CustomUserDetails me,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
        model.addAttribute("appointment", appointmentMapper.toDto(appointmentService.getAppointmentById(id)));
        boolean fromPatients = "patients".equals(from);
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        return "appointments/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(FRONT_DESK)
    public String showCreateAppointmentForm(@RequestParam(required = false) Long patientId,
                                            @RequestParam(required = false) Long doctorId,
                                            @RequestParam(required = false) String from,
                                            Model model,
                                            RedirectAttributes redirectAttributes) {
        if (patientId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای ثبت نوبت ابتدا بیمار را از فهرست انتخاب کنید.");
            return "redirect:/patients";
        }
        model.addAttribute("appointment", new AppointmentRequestDTO(patientId, doctorId, null, null));
        model.addAttribute("from", "patients".equals(from) ? "patients" : null);
        model.addAttribute("fromPatients", "patients".equals(from));
        populateCreateForm(model, patientId);
        return "appointments/form";
    }

    @PostMapping
    @PreAuthorize(FRONT_DESK)
    public String createAppointment(@Valid @ModelAttribute("appointment") AppointmentRequestDTO dto,
                                    BindingResult result,
                                    Model model,
                                    @RequestParam(required = false) String from,
                                    RedirectAttributes redirectAttributes) {
        boolean fromPatients = "patients".equals(from);
        if (!result.hasErrors()) {
            try {
                Appointment saved = appointmentService.bookAppointment(dto);
                redirectAttributes.addFlashAttribute("successMessage", "نوبت با موفقیت ثبت شد.");
                return "redirect:/appointments/" + saved.getId() + (fromPatients ? "?from=patients" : "");
            } catch (AppointmentConflictException | IllegalArgumentException | IllegalStateException e) {
                // تداخل زمانی، خارج از ساعات کاری، پزشک یا بیمار غیرفعال
                result.reject("appointment.invalid", e.getMessage());
            }
        }
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        populateCreateForm(model, dto.patientId());
        return "appointments/form";
    }

    // ---------- تغییر وضعیت ----------

    @PostMapping("/{id}/confirm")
    @PreAuthorize(FRONT_DESK)
    public String confirmAppointment(@PathVariable Long id,
                                     @RequestParam(required = false) String from,
                                     RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "نوبت تأیید شد.",
                () -> appointmentService.confirmAppointment(id), "patients".equals(from));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize(FRONT_DESK)
    public String cancelAppointment(@PathVariable Long id,
                                    @RequestParam String reason,
                                    @RequestParam(required = false) String from,
                                    RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "نوبت لغو شد.",
                () -> appointmentService.cancelAppointment(id, reason), "patients".equals(from));
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize(FRONT_DESK)
    public String rescheduleAppointment(@PathVariable Long id,
                                        @RequestParam LocalDateTime newDateTime,
                                        @RequestParam(required = false) String from,
                                        RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "زمان نوبت تغییر کرد.",
                () -> appointmentService.rescheduleAppointment(id, newDateTime), "patients".equals(from));
    }

    /** اضافه‌ی من: سرویس این دو را دارد و بدون آن‌ها هیچ نوبتی تکمیل یا «عدم مراجعه» نمی‌شد. */
    @PostMapping("/{id}/complete")
    @PreAuthorize(STAFF)
    public String completeAppointment(@PathVariable Long id,
                                      @RequestParam(required = false) String from,
                                      RedirectAttributes redirectAttributes,
                                      @AuthenticationPrincipal CustomUserDetails me) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
        return runAction(id, redirectAttributes, "ملاقات تکمیل شد.",
                () -> appointmentService.completeAppointment(id), "patients".equals(from));
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize(STAFF)
    public String markAsNoShow(@PathVariable Long id,
                               @RequestParam(required = false) String from,
                               RedirectAttributes redirectAttributes,
                               @AuthenticationPrincipal CustomUserDetails me) {
        String forbidden = forbidIfNotOwnAppointment(id, me, redirectAttributes);
        if (forbidden != null) {
            return forbidden;
        }
        return runAction(id, redirectAttributes, "عدم مراجعه‌ی بیمار ثبت شد.",
                () -> appointmentService.markAsNoShow(id), "patients".equals(from));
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
                             String successMessage, Runnable action, boolean fromPatients) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", successMessage);
        } catch (AppointmentConflictException | IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments/" + id + (fromPatients ? "?from=patients" : "");
    }

    private PageRequest sectionPage(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SECTION_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "appointmentDateTime"));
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

}