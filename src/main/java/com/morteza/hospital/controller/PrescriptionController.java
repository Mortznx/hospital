package com.morteza.hospital.controller;

import com.morteza.hospital.dto.MedicineDTO;
import com.morteza.hospital.dto.PrescriptionItemDTO;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.mapper.MedicineMapper;
import com.morteza.hospital.mapper.PrescriptionMapper;
import com.morteza.hospital.service.MedicineService;
import com.morteza.hospital.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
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
@RequestMapping("/prescriptions")
public class PrescriptionController {

    /** نسخه بخشی از پرونده‌ی پزشکی است؛ فقط مدیر و پزشک. */
    private static final String MEDICAL = "hasAnyRole('ADMIN','DOCTOR')";

    private final PrescriptionService prescriptionService;
    private final MedicineService medicineService;
    private final PrescriptionMapper prescriptionMapper;
    private final MedicineMapper medicineMapper;

    public PrescriptionController(PrescriptionService prescriptionService,
                                  MedicineService medicineService,
                                  PrescriptionMapper prescriptionMapper,
                                  MedicineMapper medicineMapper) {
        this.prescriptionService = prescriptionService;
        this.medicineService = medicineService;
        this.prescriptionMapper = prescriptionMapper;
        this.medicineMapper = medicineMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping("/{id}")
    @PreAuthorize(MEDICAL)
    public String showPrescription(@PathVariable Long id, Model model) {
        populateDetails(model, id);
        model.addAttribute("itemForm", new PrescriptionItemDTO(null, null, null, null, null, null));
        return "prescriptions/details";
    }

    /** فرم صفحه‌ی جزئیات پرونده، recordId را hidden می‌فرستد. */
    @PostMapping
    @PreAuthorize(MEDICAL)
    public String createPrescription(@RequestParam Long recordId, RedirectAttributes redirectAttributes) {
        Prescription saved = prescriptionService.createPrescription(recordId);
        redirectAttributes.addFlashAttribute("successMessage", "نسخه‌ی جدید ایجاد شد.");
        return "redirect:/prescriptions/" + saved.getId();
    }

    @PostMapping("/{id}/items")
    @PreAuthorize(MEDICAL)
    public String addMedicine(@PathVariable Long id,
                              @Valid @ModelAttribute("itemForm") PrescriptionItemDTO dto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                prescriptionService.addMedicine(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "دارو به نسخه اضافه شد.");
                return "redirect:/prescriptions/" + id;
            } catch (IllegalArgumentException | IllegalStateException e) {
                // نسخه‌ی نهایی‌شده یا داروی غیرفعال
                result.reject("prescription.invalid", e.getMessage());
            }
        }
        populateDetails(model, id);
        return "prescriptions/details";
    }

    /** اضافه‌ی من: حذف دارو (فقط تا قبل از نهایی شدن). */
    @PostMapping("/{id}/items/{itemId}/remove")
    @PreAuthorize(MEDICAL)
    public String removeMedicine(@PathVariable Long id,
                                 @PathVariable Long itemId,
                                 RedirectAttributes redirectAttributes) {
        try {
            prescriptionService.removeMedicine(id, itemId);
            redirectAttributes.addFlashAttribute("successMessage", "دارو از نسخه حذف شد.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/prescriptions/" + id;
    }

    /** اضافه‌ی من: بدون آن هیچ نسخه‌ای هرگز نهایی نمی‌شد. */
    @PostMapping("/{id}/finalize")
    @PreAuthorize(MEDICAL)
    public String finalizePrescription(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            prescriptionService.finalizePrescription(id);
            redirectAttributes.addFlashAttribute("successMessage", "نسخه نهایی شد.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/prescriptions/" + id;
    }

    // ---------- کمکی ----------

    private void populateDetails(Model model, Long id) {
        model.addAttribute("prescription", prescriptionMapper.toResponse(prescriptionService.getPrescriptionById(id)));
        List<MedicineDTO> medicines = medicineService.getActiveMedicines().stream()
                .map(medicineMapper::toDto)
                .sorted(Comparator.comparing(MedicineDTO::name))
                .toList();
        model.addAttribute("medicines", medicines);
    }
}