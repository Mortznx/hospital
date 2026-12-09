package com.morteza.hospital.controller;

import com.morteza.hospital.dto.InvoiceItemDTO;
import com.morteza.hospital.dto.InvoiceResponseDTO;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.InvoiceMapper;
import com.morteza.hospital.service.InvoiceService;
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

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/invoices")
public class InvoiceController {

    /** مشاهده، ساخت، ویرایش اقلام و صدور صورت‌حساب. */
    private static final String BILLING = "hasAnyRole('ADMIN','ACCOUNTANT','RECEPTIONIST')";
    /** لغو صورت‌حساب. */
    private static final String CAN_CANCEL = "hasAnyRole('ADMIN','ACCOUNTANT')";

    private static final int MAX_PAGE_SIZE = 100;

    private final InvoiceService invoiceService;
    private final InvoiceMapper invoiceMapper;
    private final PatientService patientService;


    public InvoiceController(InvoiceService invoiceService, InvoiceMapper invoiceMapper,PatientService patientService) {
        this.invoiceService = invoiceService;
        this.invoiceMapper = invoiceMapper;
        this.patientService = patientService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    @PreAuthorize(BILLING)
    public String listInvoices(@RequestParam(required = false) Long patientId,
                               @RequestParam(required = false) InvoiceStatus status,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               Model model) {
        Page<InvoiceResponseDTO> invoices;
        if (patientId != null) {
            invoices = toPage(invoiceService.getPatientInvoices(patientId));
        } else if (status != null) {
            invoices = toPage(invoiceService.getInvoicesByStatus(status));
        } else {
            PageRequest pageable = PageRequest.of(
                    Math.max(page, 0),
                    Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                    Sort.by(Sort.Direction.DESC, "issueDate"));
            invoices = invoiceService.getAllInvoices(pageable).map(invoiceMapper::toResponse);
        }
        model.addAttribute("invoicesPage", invoices);
        model.addAttribute("patientId", patientId);
        model.addAttribute("status", status);
        model.addAttribute("statuses", InvoiceStatus.values());   // برای فیلتر وضعیت
        return "invoices/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize(BILLING)
    public String showInvoiceDetails(@PathVariable Long id, Model model) {
        model.addAttribute("invoice", invoiceMapper.toResponse(invoiceService.getInvoiceById(id)));
        model.addAttribute("itemForm", new InvoiceItemDTO(null, 1, null));   // تعداد پیش‌فرض ۱
        return "invoices/details";
    }

    // ---------- ساخت ----------

    /** دکمه‌ی «صدور صورت‌حساب» در صفحه‌ی بیمار یک فرم POST با فیلد hidden به نام patientId است. */
    @PostMapping
    @PreAuthorize(BILLING)
    public String createInvoice(@RequestParam Long patientId, RedirectAttributes redirectAttributes) {
        Invoice saved = invoiceService.createInvoice(patientId);
        redirectAttributes.addFlashAttribute("successMessage",
                "صورت‌حساب جدید (پیش‌نویس) ایجاد شد. اقلام را اضافه کنید.");
        return "redirect:/invoices/" + saved.getId();
    }

    @GetMapping("/new")
@PreAuthorize(BILLING)
public String showCreateForm() {
    return "invoices/form";
}

    /** حسابدار بیمار را با کد ملی پیدا می‌کند، بدون دسترسی به فهرست بیماران. */
    @PostMapping("/by-national-id")
    @PreAuthorize(BILLING)
    public String createByNationalId(@RequestParam String nationalId, RedirectAttributes redirectAttributes) {
        try {
            Patient patient = patientService.getPatientByNationalId(nationalId.trim());
            Invoice saved = invoiceService.createInvoice(patient.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "صورت‌حساب جدید (پیش‌نویس) برای " + patient.getFullName() + " ایجاد شد.");
            return "redirect:/invoices/" + saved.getId();
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "بیماری با این کد ملی پیدا نشد.");
            return "redirect:/invoices/new";
        }
    }

    // ---------- اقلام (فقط در پیش‌نویس) ----------

    @PostMapping("/{id}/items")
    @PreAuthorize(BILLING)
    public String addInvoiceItem(@PathVariable Long id,
                                 @Valid @ModelAttribute("itemForm") InvoiceItemDTO dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                invoiceService.addInvoiceItem(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "قلم به صورت‌حساب اضافه شد.");
                return "redirect:/invoices/" + id;
            } catch (IllegalArgumentException | IllegalStateException e) {
                result.reject("invoice.invalid", e.getMessage());   // مثلاً صورت‌حساب دیگر پیش‌نویس نیست
            }
        }
        model.addAttribute("invoice", invoiceMapper.toResponse(invoiceService.getInvoiceById(id)));
        return "invoices/details";
    }

    /** اضافه‌ی من: حذف قلم (فقط تا قبل از صدور). */
    @PostMapping("/{id}/items/{itemId}/remove")
    @PreAuthorize(BILLING)
    public String removeInvoiceItem(@PathVariable Long id,
                                    @PathVariable Long itemId,
                                    RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "قلم حذف شد.",
                () -> invoiceService.removeInvoiceItem(id, itemId));
    }

    // ---------- صدور و لغو (اضافه‌ی من) ----------

    @PostMapping("/{id}/issue")
    @PreAuthorize(BILLING)
    public String issueInvoice(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "صورت‌حساب صادر شد. اکنون قابل پرداخت است.",
                () -> invoiceService.issueInvoice(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize(CAN_CANCEL)
    public String cancelInvoice(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "صورت‌حساب لغو شد.",
                () -> invoiceService.cancelInvoice(id));
    }

    // ---------- کمکی ----------

    private String runAction(Long id, RedirectAttributes redirectAttributes,
                             String successMessage, Runnable action) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", successMessage);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // صدور بدون قلم، حذف قلم بعد از صدور، لغو صورت‌حسابِ دارای پرداخت
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/invoices/" + id;
    }

    private Page<InvoiceResponseDTO> toPage(List<Invoice> invoices) {
        return new PageImpl<>(invoices.stream()
                .map(invoiceMapper::toResponse)
                .sorted(Comparator.comparing(InvoiceResponseDTO::issueDate).reversed())
                .toList());
    }
}