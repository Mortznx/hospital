package com.morteza.hospital.controller;

import com.morteza.hospital.dto.MedicineDTO;
import com.morteza.hospital.dto.MedicineSearchResult;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.enums.MedicineType;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.mapper.MedicineMapper;
import com.morteza.hospital.service.MedicineService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/medicines")
public class MedicineController {

    /** Everyone logged in can view; only the admin changes the medicine list. */
    private static final String CAN_MODIFY = "hasAnyRole('ADMIN','PHARMACY')";

    private final MedicineService medicineService;
    private final MedicineMapper medicineMapper;

    public MedicineController(MedicineService medicineService, MedicineMapper medicineMapper) {
        this.medicineService = medicineService;
        this.medicineMapper = medicineMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        List<Medicine> found = (q == null || q.isBlank())
                ? medicineService.getAllMedicines()
                : medicineService.searchMedicines(q);
        model.addAttribute("medicines", found.stream()
                .map(medicineMapper::toDto)
                .sorted(Comparator.comparing((MedicineDTO m) -> m.name()))
                .toList());
        model.addAttribute("q", q);
        return "medicines/list";
    }

    /** نتایج جست‌وجوی داروی فعال برای فرم ثبت پرونده (JSON). */
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','PHARMACY')")
    @org.springframework.web.bind.annotation.ResponseBody
    public List<MedicineSearchResult> searchForForm(@RequestParam(required = false) String q) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }
        return medicineService.getActiveMedicines().stream()
                .filter(m -> m.getName().toLowerCase().contains(q.trim().toLowerCase()))
                .sorted(Comparator.comparing(Medicine::getName))
                .limit(8)
                .map(m -> new MedicineSearchResult(m.getId(), m.getName(),
                        m.getMedicineType().name(), m.getUnit(), m.getStockQuantity(), m.getPrice()))
                .toList();
    }

    @GetMapping("/new")
    @PreAuthorize(CAN_MODIFY)
    public String showCreateForm(Model model) {
        model.addAttribute("medicine",
                new MedicineDTO(null, null, null, null, LocalDate.now().getYear(), 0,
                        MedicineType.OTHER, BigDecimal.ZERO, null));
        model.addAttribute("medicineTypes", MedicineType.values());
        model.addAttribute("editMode", false);
        model.addAttribute("medicineTypes", MedicineType.values());
        return "medicines/form";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String create(@Valid @ModelAttribute("medicine") MedicineDTO dto, BindingResult result,
                         Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                medicineService.createMedicine(medicineMapper.toEntity(dto));
                ra.addFlashAttribute("successMessage", "دارو با موفقیت ثبت شد.");
                return "redirect:/medicines";
            } catch (BusinessRuleException | IllegalArgumentException e) {
                result.reject("medicine.invalid", e.getMessage());
            }
        }
        model.addAttribute("editMode", false);
        model.addAttribute("medicineTypes", MedicineType.values());
        return "medicines/form";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize(CAN_MODIFY)
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("medicine", medicineMapper.toDto(medicineService.getMedicineById(id)));
        model.addAttribute("editMode", true);
        model.addAttribute("medicineId", id);
        model.addAttribute("medicineTypes", MedicineType.values());
        return "medicines/form";
    }

    @PostMapping("/{id}")
    @PreAuthorize(CAN_MODIFY)
    public String update(@PathVariable Long id, @Valid @ModelAttribute("medicine") MedicineDTO dto,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                medicineService.updateMedicine(id, medicineMapper.toEntity(dto));
                ra.addFlashAttribute("successMessage", "اطلاعات دارو به‌روزرسانی شد.");
                return "redirect:/medicines";
            } catch (BusinessRuleException | IllegalArgumentException e) {
                result.reject("medicine.invalid", e.getMessage());
            }
        }
        model.addAttribute("editMode", true);
        model.addAttribute("medicineId", id);
        model.addAttribute("medicineTypes", MedicineType.values());
        return "medicines/form";
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize(CAN_MODIFY)
    public String deactivate(@PathVariable Long id, RedirectAttributes ra) {
        medicineService.deactivateMedicine(id);
        ra.addFlashAttribute("successMessage", "دارو غیرفعال شد.");
        return "redirect:/medicines";
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize(CAN_MODIFY)
    public String activate(@PathVariable Long id, RedirectAttributes ra) {
        medicineService.activateMedicine(id);
        ra.addFlashAttribute("successMessage", "دارو فعال شد.");
        return "redirect:/medicines";
    }
}