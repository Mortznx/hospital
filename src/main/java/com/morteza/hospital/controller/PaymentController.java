package com.morteza.hospital.controller;

import com.morteza.hospital.dto.InvoiceResponseDTO;
import com.morteza.hospital.dto.PaymentDTO;
import com.morteza.hospital.entity.Payment;
import com.morteza.hospital.enums.PaymentMethod;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.InvoiceMapper;
import com.morteza.hospital.mapper.PaymentMapper;
import com.morteza.hospital.service.InvoiceService;
import com.morteza.hospital.service.PaymentService;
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

@Controller
@RequestMapping("/payments")
public class PaymentController {

    /** ثبت و مشاهده‌ی پرداخت: مدیر، حسابدار و منشی (پذیرش). */
    private static final String BILLING = "hasAnyRole('ADMIN','ACCOUNTANT','RECEPTIONIST')";

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;
    private final PaymentMapper paymentMapper;
    private final InvoiceMapper invoiceMapper;

    public PaymentController(PaymentService paymentService,
                             InvoiceService invoiceService,
                             PaymentMapper paymentMapper,
                             InvoiceMapper invoiceMapper) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
        this.paymentMapper = paymentMapper;
        this.invoiceMapper = invoiceMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- ثبت پرداخت ----------

    @GetMapping("/new")
    @PreAuthorize(BILLING)
    public String showPaymentForm(@RequestParam Long invoiceId,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        InvoiceResponseDTO invoice = invoiceMapper.toResponse(invoiceService.getInvoiceById(invoiceId));
        if (!invoice.payable()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "در وضعیت فعلی این صورت‌حساب، پرداخت پذیرفته نمی‌شود.");
            return "redirect:/invoices/" + invoiceId;
        }
        model.addAttribute("payment", new PaymentDTO(invoiceId, invoice.remainingAmount(), null, null));
        populateForm(model, invoice);
        return "payments/form";
    }

    @PostMapping
    @PreAuthorize(BILLING)
    public String makePayment(@Valid @ModelAttribute("payment") PaymentDTO dto,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Payment saved = paymentService.makePayment(dto);
                redirectAttributes.addFlashAttribute("successMessage", "پرداخت با موفقیت ثبت شد.");
                return "redirect:/payments/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                // شماره‌ی پیگیری تکراری، مبلغ بیشتر از مانده، صورت‌حساب غیرقابل‌پرداخت
                result.reject("payment.invalid", e.getMessage());
            }
        }
        // خلاصه‌ی صورت‌حساب را تازه از دیتابیس می‌خوانیم (ممکن است مانده عوض شده باشد)
        InvoiceResponseDTO invoice = (dto.invoiceId() != null)
                ? invoiceMapper.toResponse(invoiceService.getInvoiceById(dto.invoiceId()))
                : null;
        populateForm(model, invoice);
        return "payments/form";
    }

    // ---------- رسید ----------

    @GetMapping("/{id}")
    @PreAuthorize(BILLING)
    public String showPaymentDetails(@PathVariable Long id, Model model) {
        model.addAttribute("payment", paymentMapper.toResponse(paymentService.getPaymentById(id)));
        return "payments/details";
    }

    // ---------- کمکی ----------

    private void populateForm(Model model, InvoiceResponseDTO invoice) {
        model.addAttribute("paymentMethods", PaymentMethod.values());
        if (invoice != null) {
            model.addAttribute("invoice", invoice);
        }
    }
}