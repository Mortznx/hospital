package com.morteza.hospital.controller;

import com.morteza.hospital.dto.BedDTO;
import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.BedMapper;
import com.morteza.hospital.mapper.RoomMapper;
import com.morteza.hospital.service.BedService;
import com.morteza.hospital.service.RoomService;
import com.morteza.hospital.service.AdmissionService;
import com.morteza.hospital.mapper.AdmissionMapper;
import com.morteza.hospital.mapper.PatientMapper;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/beds")
public class BedController {

    /** ساختن تخت فقط برای مدیر. */
    private static final String CAN_CREATE = "hasRole('ADMIN')";
    /** تغییر وضعیت تخت (تعمیرات/آزادسازی). */
    private static final String FRONT_DESK = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private final BedService bedService;
    private final RoomService roomService;
    private final BedMapper bedMapper;
    private final RoomMapper roomMapper;
    private final AdmissionService admissionService;   // ← جدید
    private final AdmissionMapper admissionMapper;     // ← جدید
    private final PatientMapper patientMapper;         // ← جدید

    public BedController(BedService bedService, RoomService roomService,
                     AdmissionService admissionService,
                     BedMapper bedMapper, RoomMapper roomMapper,
                     AdmissionMapper admissionMapper,
                     PatientMapper patientMapper) {
        this.bedService = bedService;
        this.roomService = roomService;
        this.admissionService = admissionService;
        this.bedMapper = bedMapper;
        this.roomMapper = roomMapper;
        this.admissionMapper = admissionMapper;
        this.patientMapper = patientMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    public String listBeds(@RequestParam(required = false) Long roomId, Model model) {
        List<Bed> beds = (roomId != null) ? bedService.getBedsByRoom(roomId) : bedService.getAllBeds();
        model.addAttribute("beds", toSortedDtos(beds));
        model.addAttribute("roomId", roomId);
        model.addAttribute("onlyAvailable", false);
        return "beds/list";
    }

    @GetMapping("/available")
    public String listAvailableBeds(Model model) {
        model.addAttribute("beds", toSortedDtos(bedService.getAvailableBeds()));
        model.addAttribute("roomId", null);
        model.addAttribute("onlyAvailable", true);
        return "beds/list";
    }

    @GetMapping("/{id}")
    public String showBedDetails(@PathVariable Long id, Model model) {
        model.addAttribute("bed", bedMapper.toDto(bedService.getBedById(id)));
        // بیمار بستریِ فعال این تخت (در صورت وجود) با اطلاعات کامل
        admissionService.getActiveAdmissionByBedId(id).ifPresent(a -> {
            model.addAttribute("admission", admissionMapper.toResponse(a));
            model.addAttribute("patient", patientMapper.toDto(a.getPatient()));
        });
        return "beds/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(CAN_CREATE)
    public String showCreateBedForm(@RequestParam(required = false) Long roomId,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (roomId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "برای ثبت تخت ابتدا اتاق را از فهرست انتخاب کنید.");
            return "redirect:/rooms";
        }
        model.addAttribute("bedForm", new BedDTO(null, null, roomId, null, null, null, null));
        populateCreateForm(model, roomId);
        return "beds/form";
    }

    @PostMapping
    @PreAuthorize(CAN_CREATE)
    public String createBed(@Valid @ModelAttribute("bedForm") BedDTO dto,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Bed saved = bedService.createBed(dto.roomId(), dto.bedNumber());
                redirectAttributes.addFlashAttribute("successMessage", "تخت با موفقیت ثبت شد.");
                return "redirect:/beds/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException e) {
                result.reject("bed.invalid", e.getMessage());   // شماره‌ی تکراری در همان اتاق
            }
        }
        populateCreateForm(model, dto.roomId());
        return "beds/form";
    }

    // ---------- تغییر وضعیت (اضافه‌ی من) ----------

    @PostMapping("/{id}/maintenance")
    @PreAuthorize(FRONT_DESK)
    public String setBedUnderMaintenance(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "تخت در وضعیت تعمیرات قرار گرفت.",
                () -> bedService.setBedUnderMaintenance(id));
    }

    @PostMapping("/{id}/release")
    @PreAuthorize(FRONT_DESK)
    public String releaseBed(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "تخت آزاد شد.",
                () -> bedService.releaseBed(id));
    }

    // ---------- کمکی ----------

    private String runAction(Long id, RedirectAttributes redirectAttributes,
                             String successMessage, Runnable action) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", successMessage);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // تخت اشغال‌شده نمی‌تواند به تعمیرات برود؛ تخت دارای بستری فعال با این مسیر آزاد نمی‌شود
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (ObjectOptimisticLockingFailureException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "وضعیت این تخت هم‌زمان توسط کاربر دیگری تغییر کرد. دوباره تلاش کنید.");
        }
        return "redirect:/beds/" + id;
    }

    private void populateCreateForm(Model model, Long roomId) {
        if (roomId != null) {
            model.addAttribute("room", roomMapper.toDto(roomService.getRoomById(roomId)));
        }
    }

    private List<BedDTO> toSortedDtos(List<Bed> beds) {
        return beds.stream()
                .map(bedMapper::toDto)
                .sorted(Comparator.comparing(BedDTO::roomNumber).thenComparing(BedDTO::bedNumber))
                .toList();
    }
}