package com.morteza.hospital.controller;

import com.morteza.hospital.dto.TariffDTO;
import com.morteza.hospital.entity.Tariff;
import com.morteza.hospital.exception.BusinessRuleException;
import com.morteza.hospital.service.TariffService;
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

import java.math.BigDecimal;
import java.util.List;

/**
 * صفحه‌ی «تعرفه‌های پایه» در بخش مالی — <b>فقط مدیر سیستم</b>.
 * مبلغ این تعرفه‌ها مبنای همه‌ی محاسبات خودکار صورت‌حساب است
 * (ویزیت نوبت، پایه‌ی بستری، اقامت شبانه).
 */
@Controller
@RequestMapping("/finance/tariffs")
@PreAuthorize("hasRole('ADMIN')")
public class TariffController {

    private static final String SYSTEM_NOTE =
            "کد این تعرفه سیستمی است و مبنای محاسبه‌ی خودکار صورت‌حساب؛ فقط عنوان و مبلغ قابل تغییر است.";

    private final TariffService tariffService;

    public TariffController(TariffService tariffService) {
        this.tariffService = tariffService;
    }

    @GetMapping
    public String list(Model model) {
        List<TariffDTO> tariffs = tariffService.getAllTariffs().stream()
                .map(this::toDto)
                .toList();
        model.addAttribute("tariffs", tariffs);
        model.addAttribute("systemCodes", TariffService.SYSTEM_CODES);
        model.addAttribute("totalAmount", tariffs.stream()
                .filter(TariffDTO::active)
                .map(TariffDTO::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "tariffs/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("tariff", new TariffDTO(null, null, null, BigDecimal.ZERO, true, null));
        model.addAttribute("editMode", false);
        model.addAttribute("codeLocked", false);
        return "tariffs/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("tariff") TariffDTO dto, BindingResult result,
                         Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                tariffService.createTariff(dto);
                ra.addFlashAttribute("successMessage", "تعرفه ثبت شد.");
                return "redirect:/finance/tariffs";
            } catch (BusinessRuleException | IllegalArgumentException e) {
                result.reject("tariff.invalid", e.getMessage());
            }
        }
        model.addAttribute("editMode", false);
        model.addAttribute("codeLocked", false);
        return "tariffs/form";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("tariff", toDto(tariffService.getTariffById(id)));
        model.addAttribute("editMode", true);
        model.addAttribute("codeLocked", true);          // کد قابل تغییر نیست
        model.addAttribute("codeNote", SYSTEM_NOTE);
        return "tariffs/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("tariff") TariffDTO dto,
                         BindingResult result, Model model, RedirectAttributes ra) {
        // کد تعرفه در ویرایش تغییر نمی‌کند؛ پس خطای اعتبارسنجیِ کد مانع ذخیره نمی‌شود
        boolean onlyCodeErrors = !result.getFieldErrors().isEmpty()
                && result.getFieldErrors().stream().allMatch(fe -> "code".equals(fe.getField()));
        if (!result.hasErrors() || onlyCodeErrors) {
            try {
                tariffService.updateTariff(id, dto);
                ra.addFlashAttribute("successMessage", "تعرفه به‌روزرسانی شد.");
                return "redirect:/finance/tariffs";
            } catch (BusinessRuleException | IllegalArgumentException e) {
                result.reject("tariff.invalid", e.getMessage());
            }
        }
        model.addAttribute("editMode", true);
        model.addAttribute("codeLocked", true);
        model.addAttribute("codeNote", SYSTEM_NOTE);
        return "tariffs/form";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes ra) {
        tariffService.deactivateTariff(id);
        ra.addFlashAttribute("successMessage", "تعرفه غیرفعال شد (در محاسبات صفر گرفته می‌شود).");
        return "redirect:/finance/tariffs";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes ra) {
        tariffService.activateTariff(id);
        ra.addFlashAttribute("successMessage", "تعرفه فعال شد.");
        return "redirect:/finance/tariffs";
    }

    private TariffDTO toDto(Tariff t) {
        return new TariffDTO(t.getId(), t.getCode(), t.getTitle(), t.getAmount(),
                t.isActive(), t.getUpdatedAt());
    }
}