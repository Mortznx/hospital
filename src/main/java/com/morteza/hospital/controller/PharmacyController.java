package com.morteza.hospital.controller;

import com.morteza.hospital.dto.PrescriptionListItem;
import com.morteza.hospital.dto.PrescriptionResponseDTO;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.mapper.PrescriptionMapper;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.PrescriptionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * صفحه‌ی اصلی داروخانه: فهرست «نسخه‌های تجویزی» و جزئیات هر نسخه.
 * هر نسخه = یک پرونده‌ی پزشکی که حداقل یک قلم دارو دارد.
 * چاپ = تحویل دارو و کسر موجودی (فقط یک بار).
 */
@Controller
@RequestMapping("/pharmacy")
@PreAuthorize("hasAnyRole('PHARMACY','ADMIN')")
public class PharmacyController {

    private final PrescriptionService prescriptionService;
    private final PrescriptionMapper prescriptionMapper;

    public PharmacyController(PrescriptionService prescriptionService,
                              PrescriptionMapper prescriptionMapper) {
        this.prescriptionService = prescriptionService;
        this.prescriptionMapper = prescriptionMapper;
    }

    /** فهرست همه‌ی نسخه‌های تجویزی (جدیدترین اول). */
    @GetMapping("/prescriptions")
    public String list(Model model) {
        List<PrescriptionListItem> items = prescriptionService.getAllPrescriptions().stream()
                .filter(p -> !p.getItems().isEmpty())
                .map(prescriptionMapper::toListItem)
                .toList();
        model.addAttribute("prescriptions", items);
        return "pharmacy/prescriptions";
    }

    /** جزئیات یک نسخه + دکمه‌ی چاپ. */
    @GetMapping("/prescriptions/{id}")
    public String details(@PathVariable Long id, Model model) {
        PrescriptionResponseDTO p = prescriptionMapper.toResponse(prescriptionService.getPrescriptionById(id));
        model.addAttribute("prescription", p);
        return "pharmacy/prescription-details";
    }

    /** چاپ نسخه: نسخه علامت‌خورده و موجودی کسر می‌شود. */
    @PostMapping("/prescriptions/{id}/print")
    public String print(@PathVariable Long id,
                        @AuthenticationPrincipal CustomUserDetails me,
                        RedirectAttributes ra) {
        try {
            prescriptionService.printPrescription(id, me.getUsername());
            ra.addFlashAttribute("successMessage", "نسخه چاپ شد و موجودی انبار کسر شد.");
        } catch (IllegalStateException | BusinessRuleException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/pharmacy/prescriptions/" + id;
    }
}
