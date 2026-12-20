package com.morteza.hospital.controller;

import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.EquipmentRequestService;
import com.morteza.hospital.service.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.List;

/**
 * «درخواست‌های بخش» — <b>فقط کاربر بخش</b> (پذیرشِ متصل به یک بخش).
 * <p>
 * مدیر سیستم به این صفحه دسترسی ندارد (نه در منو و نه با آدرس مستقیم).
 * <p>
 * فهرست درخواست‌های تجهیزات <b>همه‌ی پرستاران همان بخش</b>. برای درخواست‌هایی که
 * انبار تایید ارسال کرده است، دو گزینه وجود دارد:
 * <ul>
 *   <li><b>تایید دریافت</b> — بلافاصله ممکن است.</li>
 *   <li><b>عدم دریافت</b> — فقط بعد از ۱۰ دقیقه از تایید ارسال (فرصت رسیدن محموله)؛
 *       این کنترل هم در دکمه‌ی قالب و هم در سمت سرور اعمال می‌شود.</li>
 * </ul>
 */
@Controller
@RequestMapping("/department/equipment-requests")
@PreAuthorize("hasRole('RECEPTIONIST')")
public class DepartmentEquipmentController {

    private final EquipmentRequestService equipmentRequestService;
    private final DepartmentService departmentService;
    private final UserService userService;

    public DepartmentEquipmentController(EquipmentRequestService equipmentRequestService,
                                         DepartmentService departmentService,
                                         UserService userService) {
        this.equipmentRequestService = equipmentRequestService;
        this.departmentService = departmentService;
        this.userService = userService;
    }

    @GetMapping
    public String listRequests(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        Long departmentId = me.getDepartmentId();
        // حساب پذیرشِ بدون بخش، داده‌ای برای نمایش ندارد (به‌جای ۵۰۰ یا نمایش همه‌ی بخش‌ها)
        model.addAttribute("requests", (departmentId != null)
                ? equipmentRequestService.getRequestsOfDepartment(departmentId)
                : List.of());
        model.addAttribute("missingDepartment", departmentId == null);
        model.addAttribute("departmentName", (departmentId != null)
                ? departmentService.getDepartmentById(departmentId).getName() : null);
        model.addAttribute("now", LocalDateTime.now());
        model.addAttribute("graceMinutes", EquipmentRequest.NOT_RECEIVED_GRACE.toMinutes());
        model.addAttribute("active", "department-equipment");
        return "department/equipment-requests";
    }

    /**
     * تایید دریافت محموله توسط بخش (بدون محدودیت زمانی).
     * <p>
     * در همین لحظه هزینه‌ی اقلامِ قیمت‌دار روی صورت‌حسابِ باز بیمار ثبت می‌شود؛
     * اقلام رایگان (قیمت صفر) ردیفی نمی‌سازند.
     */
    @PostMapping("/{id}/receive")
    public String receive(@PathVariable Long id,
                          @AuthenticationPrincipal CustomUserDetails me,
                          RedirectAttributes redirectAttributes) {
        try {
            assertSameDepartment(id, me);
            var result = equipmentRequestService.confirmReceiptAndCharge(
                    id, userService.getUserById(me.getId()));
            BigDecimal charged = result.chargedAmount();
            redirectAttributes.addFlashAttribute("successMessage",
                    charged.signum() > 0
                            ? "تایید دریافت ثبت شد؛ مبلغ " + money(charged)
                              + " تومان بابت تجهیزات به صورت‌حساب بیمار اضافه شد."
                            : "تایید دریافت ثبت شد؛ اقلام این درخواست رایگان بودند و هزینه‌ای به صورت‌حساب اضافه نشد.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/department/equipment-requests";
    }

    /** اعلام عدم دریافت؛ فقط بعد از مهلت ۱۰ دقیقه از تایید ارسال. */
    @PostMapping("/{id}/not-received")
    public String notReceived(@PathVariable Long id,
                              @AuthenticationPrincipal CustomUserDetails me,
                              RedirectAttributes redirectAttributes) {
        return runAction(id, me, redirectAttributes,
                "«عدم دریافت» ثبت شد؛ درخواست برای ارسال مجدد به انبار رفت.",
                () -> equipmentRequestService.markNotReceived(id, userService.getUserById(me.getId())));
    }

    // ---------- کمکی ----------

    private String runAction(Long id, CustomUserDetails me, RedirectAttributes redirectAttributes,
                             String okMessage, Runnable action) {
        try {
            assertSameDepartment(id, me);
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", okMessage);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/department/equipment-requests";
    }

    /** قالب‌بندی مبلغ برای پیام (بدون اعشار و با جداکننده‌ی هزارگان). */
    private static String money(BigDecimal amount) {
        return new DecimalFormat("#,###").format(amount);
    }

    /** کاربر بخش فقط روی درخواست‌های بخش خودش عمل می‌کند. */
    private void assertSameDepartment(Long requestId, CustomUserDetails me) {
        Long departmentId = me.getDepartmentId();
        if (departmentId == null) {
            throw new AccessDeniedException("حساب شما به هیچ بخشی متصل نیست.");
        }
        EquipmentRequest request = equipmentRequestService.getRequestById(requestId);
        if (request.getDepartment() == null
                || !departmentId.equals(request.getDepartment().getId())) {
            throw new AccessDeniedException("این درخواست مربوط به بخش شما نیست.");
        }
    }
}
