package com.morteza.hospital.controller;

import com.morteza.hospital.dto.AdmissionDTO;
import com.morteza.hospital.dto.AdmissionResponseDTO;
import com.morteza.hospital.dto.BedDTO;
import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.mapper.AdmissionMapper;
import com.morteza.hospital.mapper.BedMapper;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.security.NurseAccessGuard;
import com.morteza.hospital.service.AdmissionService;
import com.morteza.hospital.service.BedService;
import com.morteza.hospital.service.NurseService;
import com.morteza.hospital.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/admissions")
public class AdmissionController {

    /** مشاهده، ترخیص و انتقال */
    private static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR')";
    /** ثبت بستری */
    private static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";
    /**
     * مشاهده‌ی بستری‌ها (فقط خواندن): کادر بالینی + پرستار.
     * پرستار فقط بستری‌های بیمارانِ خودش را می‌بیند (کنترل داده‌ای در {@link NurseAccessGuard}).
     */
    private static final String VIEWERS = "hasAnyRole('ADMIN','RECEPTIONIST','DOCTOR','NURSE')";

    private final AdmissionService admissionService;
    private final PatientService patientService;
    private final BedService bedService;
    private final NurseService nurseService;
    private final NurseAccessGuard nurseAccessGuard;
    private final AdmissionMapper admissionMapper;
    private final PatientMapper patientMapper;
    private final BedMapper bedMapper;

    public AdmissionController(AdmissionService admissionService,
                               PatientService patientService,
                               BedService bedService,
                               AdmissionMapper admissionMapper,
                               PatientMapper patientMapper,
                               BedMapper bedMapper,
                               NurseService nurseService,
                               NurseAccessGuard nurseAccessGuard) {
        this.admissionService = admissionService;
        this.patientService = patientService;
        this.bedService = bedService;
        this.nurseService = nurseService;
        this.nurseAccessGuard = nurseAccessGuard;
        this.admissionMapper = admissionMapper;
        this.patientMapper = patientMapper;
        this.bedMapper = bedMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    /** پیش‌فرض: بستری‌های فعال. با patientId: سابقه‌ی بستری همان بیمار. */
    @GetMapping
    @PreAuthorize(VIEWERS)
    public String listAdmissions(@RequestParam(required = false) Long patientId,
                                 @RequestParam(required = false) String from,
                                 @AuthenticationPrincipal CustomUserDetails me,
                                 Model model) {
        Long nurseId = nurseAccessGuard.nurseIdOf(me);
        List<Admission> admissions;
        if (patientId != null) {
            // پرستار فقط سابقه‌ی بستری بیمارانِ خودش را می‌بیند
            nurseAccessGuard.assertCanSeePatient(me, patientId);
            admissions = admissionService.getPatientAdmissions(patientId);
        } else if (nurseId != null) {
            // بدون patientId، پرستار بستری‌های فعالِ خودش را می‌بیند (نه همه‌ی بخش/بیمارستان)
            admissions = admissionService.getActiveAdmissionsOfNurse(nurseId);
        } else {
            admissions = admissionService.getActiveAdmissions();
        }

        boolean fromPatients = "patients".equals(from) && patientId != null;
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        model.addAttribute("admissions", admissions.stream()
                .map(admissionMapper::toResponse)
                .sorted(Comparator.comparing(AdmissionResponseDTO::admissionDate).reversed())
                .toList());
        model.addAttribute("patientId", patientId);
        return "admissions/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize(VIEWERS)
    public String showAdmissionDetails(@PathVariable Long id,
                                       @RequestParam(required = false) String from,
                                       @AuthenticationPrincipal CustomUserDetails me,
                                       Model model) {
        Admission admission = admissionService.getAdmissionById(id);
        // پرستار فقط بستریِ بیمارانِ خودش را می‌بیند
        nurseAccessGuard.assertCanSeePatient(me, admission.getPatient().getId());
        model.addAttribute("admission", admissionMapper.toResponse(admission));
        boolean fromPatients = "patients".equals(from);
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        if (admission.getStatus() == AdmissionStatus.ADMITTED) {
            model.addAttribute("availableBeds", availableBeds());   // برای فرم انتقال
        }
        return "admissions/details";
    }

    // ---------- بستری ----------

    @GetMapping("/new")
    @PreAuthorize(FRONT_DESK)
    public String showAdmissionForm(@RequestParam(required = false) Long patientId,
                                    @RequestParam(required = false) String from,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        boolean fromPatients = "patients".equals(from);
        if (patientId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای بستری ابتدا بیمار را از فهرست انتخاب کنید.");
            return "redirect:/patients";
        }
        Long activeAdmissionId = admissionService.getPatientAdmissions(patientId).stream()
                .filter(a -> a.getStatus() == AdmissionStatus.ADMITTED)
                .findFirst()
                .map(Admission::getId)
                .orElse(null);
        if (activeAdmissionId != null) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "این بیمار هم‌اکنون بستری است؛ برای انتقال به تخت دیگر از فرم «انتقال به تخت دیگر» استفاده کنید.");
            return "redirect:/admissions/" + activeAdmissionId + (fromPatients ? "?from=patients" : "");
        }
        model.addAttribute("admission", new AdmissionDTO(patientId, null, null));
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        populateForm(model, patientId);
        return "admissions/form";
    }

    @PostMapping
    @PreAuthorize(FRONT_DESK)
    public String createAdmission(@Valid @ModelAttribute("admission") AdmissionDTO dto,
                                  BindingResult result,
                                  Model model,
                                  @RequestParam(required = false) String from,
                                  RedirectAttributes redirectAttributes) {
        boolean fromPatients = "patients".equals(from);
        if (!result.hasErrors()) {
            try {
                Admission saved = admissionService.admitPatient(dto);
                redirectAttributes.addFlashAttribute("successMessage", "بیمار بستری شد.");
                return "redirect:/admissions/" + saved.getId() + (fromPatients ? "?from=patients" : "");
            } catch (IllegalArgumentException | IllegalStateException e) {
                // بیمار غیرفعال یا قبلاً بستری، تخت پر یا در تعمیر
                result.reject("admission.invalid", e.getMessage());
            } catch (ObjectOptimisticLockingFailureException e) {
                // دو نفر هم‌زمان همین تخت را گرفتند؛ تراکنش ما برگشت خورده و چیزی ذخیره نشده
                result.reject("admission.conflict",
                        "این تخت هم‌زمان توسط درخواست دیگری گرفته شد. تخت دیگری انتخاب کنید.");
            }
        }
        model.addAttribute("from", fromPatients ? "patients" : null);
        model.addAttribute("fromPatients", fromPatients);
        populateForm(model, dto.patientId());
        return "admissions/form";
    }

    // ---------- ترخیص و انتقال ----------

    @PostMapping("/{id}/discharge")
    @PreAuthorize(STAFF)
    public String dischargePatient(@PathVariable Long id,
                                   @RequestParam(required = false) String from,
                                   RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "بیمار ترخیص شد.",
                () -> admissionService.dischargePatient(id), "patients".equals(from));
    }

    @PostMapping("/{id}/transfer")
    @PreAuthorize(STAFF)
    public String transferPatient(@PathVariable Long id,
                                  @RequestParam Long newBedId,
                                  @RequestParam(required = false) String from,
                                  RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "بیمار به تخت جدید منتقل شد.",
                () -> admissionService.transferPatient(id, newBedId), "patients".equals(from));
    }

    // ---------- کمکی ----------

    private String runAction(Long id, RedirectAttributes redirectAttributes,
                             String successMessage, Runnable action, boolean fromPatients) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", successMessage);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (ObjectOptimisticLockingFailureException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "این اطلاعات هم‌زمان توسط کاربر دیگری تغییر کرد. دوباره تلاش کنید.");
        }
        return "redirect:/admissions/" + id + (fromPatients ? "?from=patients" : "");
    }

    private void populateForm(Model model, Long patientId) {
        if (patientId != null) {
            model.addAttribute("selectedPatient",
                    patientMapper.toDto(patientService.getPatientById(patientId)));
        }
        model.addAttribute("availableBeds", availableBeds());
        // همه‌ی پرستارانِ فعال؛ در فرم بر اساس بخشِ تختِ انتخابی فیلتر می‌شوند
        model.addAttribute("nurses", nurseService.getActiveNurseOptions());
    }

    private List<BedDTO> availableBeds() {
        return bedService.getAvailableBeds().stream()
                .map(bedMapper::toDto)
                .sorted(Comparator.comparing(BedDTO::roomNumber).thenComparing(BedDTO::bedNumber))
                .toList();
    }
}