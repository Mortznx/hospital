package com.morteza.hospital.controller;

import com.morteza.hospital.dto.InvoiceItemDTO;
import com.morteza.hospital.dto.InvoiceResponseDTO;
import com.morteza.hospital.dto.PatientInvoiceResult;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.InvoiceMapper;
import com.morteza.hospital.service.ChargingService;
import com.morteza.hospital.service.InvoiceService;
import com.morteza.hospital.service.PatientService;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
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

    /**
     * حذف قلم صورت‌حساب <b>فقط مدیر سیستم</b>.
     * حسابدار و پذیرش می‌توانند قلم اضافه کنند یا مبلغ را ببینند، ولی خط‌زدنِ اقلامِ مالی
     * (که می‌تواند بدهی یا دریافتی را پنهان کند) تنها در اختیار مدیر است.
     */
    private static final String CAN_REMOVE_ITEM = "hasRole('ADMIN')";
    /**
     * ترخیص بیمار از روی صورت‌حساب تسویه‌شده.
     * حسابدار هم مجاز است: کسی که پول را می‌گیرد باید بتواند بیمار را ترخیص کند.
     */
    private static final String CAN_DISCHARGE = "hasAnyRole('ADMIN','ACCOUNTANT','RECEPTIONIST','DOCTOR')";

    private static final int MAX_PAGE_SIZE = 100;

    private static final Logger log = LoggerFactory.getLogger(InvoiceController.class);

    private final InvoiceService invoiceService;
    private final ChargingService chargingService;
    private final InvoiceMapper invoiceMapper;
    private final PatientService patientService;


    public InvoiceController(InvoiceService invoiceService, InvoiceMapper invoiceMapper,
                             PatientService patientService, ChargingService chargingService) {
        this.chargingService = chargingService;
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
        populateInvoiceModel(id, model);
        return "invoices/details";
    }

    /** داده‌های مشترک صفحه‌ی صورت‌حساب (هم در نمایش، هم در بازگشت از خطای «افزودن قلم»). */
    private void populateInvoiceModel(Long id, Model model) {
        // حسابدار که صورت‌حساب را باز می‌کند، هزینه‌ی اقامت تا همین لحظه با تعرفه‌ی پایه
        // بازمحاسبه می‌شود (قلم تکراری ساخته نمی‌شود؛ همان قلم به‌روز می‌شود).
        try {
            chargingService.syncInpatientCharges(id);
        } catch (RuntimeException e) {
            // خطای محاسبه‌ی اقامت نباید صفحه‌ی صورت‌حساب را ۵۰۰ کند
            log.warn("Recalculating the stay charge of invoice {} failed", id, e);
        }

        InvoiceResponseDTO invoice = invoiceMapper.toResponse(invoiceService.getInvoiceById(id));
        model.addAttribute("invoice", invoice);
        // دکمه‌ی ترخیص: صورت‌حساب تسویه‌شده + بیمارِ هنوز بستری
        boolean patientAdmitted = invoiceService.hasActiveAdmission(invoice.patientId());
        model.addAttribute("patientAdmitted", patientAdmitted);
        model.addAttribute("canDischarge",
                invoice.status() == InvoiceStatus.PAID && patientAdmitted);
        model.addAttribute("itemForm", new InvoiceItemDTO(null, 1, null));   // تعداد پیش‌فرض ۱
    }

    // ---------- ساخت ----------

    /**
     * دکمه‌ی «صورت‌حساب بیمار» در صفحه‌ی بیمار یک فرم POST با فیلد hidden به نام patientId است.
     * برای هر بیمار فقط یک صورت‌حساب وجود دارد: اگر دارد، همان باز می‌شود.
     */
    @PostMapping
    @PreAuthorize(BILLING)
    public String openPatientInvoice(@RequestParam Long patientId, RedirectAttributes redirectAttributes) {
        try {
            PatientInvoiceResult result = invoiceService.openPatientInvoice(patientId);
            redirectAttributes.addFlashAttribute("successMessage", openMessage(result));
            return "redirect:/invoices/" + result.invoice().getId();
        } catch (IllegalArgumentException | IllegalStateException | DataIntegrityViolationException e) {
            // به جای صفحه‌ی ۵۰۰، علت واقعی در لاگ و پیام فارسی روی صفحه‌ی بیمار
            log.warn("Opening the invoice of patient {} failed", patientId, e);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "باز کردن صورت‌حساب این بیمار ممکن نشد: " + e.getMessage());
            return "redirect:/patients/" + patientId;
        }
    }

    /** پیام متناسب با این‌که ردیف تازه ساخته شد، صورت‌حساب موجود باز شد، یا لغوشده بازگشایی شد. */
    private static String openMessage(PatientInvoiceResult result) {
        String unique = "برای هر بیمار فقط یک صورت‌حساب وجود دارد؛ اقلام جدید به همین اضافه می‌شوند.";
        if (result.created()) {
            return "صورت‌حساب (پیش‌نویس) بیمار ساخته شد. " + unique;
        }
        if (result.reopened()) {
            return "صورت‌حساب لغوشده‌ی بیمار بازگشایی شد (وضعیت فعلی: "
                    + result.invoice().getStatus() + "). " + unique;
        }
        return "صورت‌حساب بیمار باز شد. " + unique;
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
            PatientInvoiceResult result = invoiceService.openPatientInvoice(patient.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "صورت‌حساب " + patient.getFullName() + ": " + openMessage(result));
            return "redirect:/invoices/" + result.invoice().getId();
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "بیماری با این کد ملی پیدا نشد.");
            return "redirect:/invoices/new";
        } catch (IllegalArgumentException | IllegalStateException | DataIntegrityViolationException e) {
            log.warn("Opening the invoice by national id failed", e);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "باز کردن صورت‌حساب ممکن نشد: " + e.getMessage());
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
        populateInvoiceModel(id, model);
        return "invoices/details";
    }

    /** حذف قلم: فقط مدیر سیستم (و فقط تا قبل از صدور). */
    @PostMapping("/{id}/items/{itemId}/remove")
    @PreAuthorize(CAN_REMOVE_ITEM)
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

    /** ترخیص بیمار: فقط بعد از تسویه‌ی کامل صورت‌حساب. */
    @PostMapping("/{id}/discharge")
    @PreAuthorize(CAN_DISCHARGE)
    public String dischargePatient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            invoiceService.dischargePatient(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "بیمار ترخیص شد و تخت آزاد شد. صورت‌حساب تسویه‌شده در فهرست صورت‌حساب‌ها باقی می‌ماند.");
        } catch (RuntimeException e) {
            // تراکنش سرویس همین‌جا رول‌بک شده است؛ علت کامل در لاگ و خلاصه‌ی آن روی صفحه
            log.error("Discharging the patient of invoice {} failed", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", "ترخیص انجام نشد: " + reasonOf(e));
        }
        return "redirect:/invoices/" + id;
    }

    /** پیام کوتاه و قابل‌فهم از عمیق‌ترین علت استثنا (به‌جای نام کلاس فنی). */
    private static String reasonOf(RuntimeException e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return (message == null || message.isBlank()) ? root.getClass().getSimpleName() : message;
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