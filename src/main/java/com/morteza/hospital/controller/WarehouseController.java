package com.morteza.hospital.controller;

import com.morteza.hospital.entity.Equipment;
import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.enums.EquipmentRequestStatus;
import com.morteza.hospital.security.CustomUserDetails;
import com.morteza.hospital.service.EquipmentRequestService;
import com.morteza.hospital.service.EquipmentService;
import com.morteza.hospital.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * بخش «انبار» — فقط نقش {@code WAREHOUSE} (و مدیر).
 * <p>
 * سه فهرست کاری + دو فهرست پیگیری:
 * <ol>
 *   <li>{@code PENDING} — بررسی‌نشده: پرینت ⇒ کاهش موجودی ⇒ انتقال به «در حال بررسی»</li>
 *   <li>{@code IN_REVIEW} — در حال بررسی: تایید ارسال ⇒ «ارسال‌شده»</li>
 *   <li>{@code DISPATCHED} — ارسال‌شده (در انتظار تایید دریافت بخش)</li>
 *   <li>{@code NOT_RECEIVED} — عدم دریافت: ارسال مجدد ⇒ برمی‌گردد به «ارسال‌شده»</li>
 *   <li>{@code RECEIVED} — دریافت‌شده: بخش «تایید دریافت» زده است؛ فقط برای مشاهده و پیگیری</li>
 * </ol>
 * به‌علاوه «موجودی انبار».
 */
@Controller
@RequestMapping("/warehouse")
@PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
public class WarehouseController {

    private final EquipmentRequestService equipmentRequestService;
    private final EquipmentService equipmentService;
    private final UserService userService;

    public WarehouseController(EquipmentRequestService equipmentRequestService,
                               EquipmentService equipmentService,
                               UserService userService) {
        this.equipmentRequestService = equipmentRequestService;
        this.equipmentService = equipmentService;
        this.userService = userService;
    }

    // ---------- فهرست‌ها ----------

    @GetMapping("/requests")
    public String listRequests(@RequestParam(defaultValue = "PENDING") EquipmentRequestStatus status,
                               Model model) {
        model.addAttribute("status", status);
        model.addAttribute("requests", equipmentRequestService.getRequestsByStatus(status));
        model.addAttribute("counts", counts());
        model.addAttribute("active", sectionOf(status));
        return "warehouse/requests";
    }

    // ---------- پرینت (کاهش موجودی) ----------

    /**
     * پرینت درخواست: موجودی اقلام کم می‌شود و درخواست به «در حال بررسی» می‌رود.
     * سپس برگه‌ی قابل چاپ باز می‌شود.
     */
    @PostMapping("/requests/{id}/print")
    public String printRequest(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails me,
                               RedirectAttributes redirectAttributes) {
        try {
            equipmentRequestService.printAndDecreaseStock(id, userService.getUserById(me.getId()));
            redirectAttributes.addFlashAttribute("successMessage",
                    "پرینت ثبت شد؛ موجودی انبار کسر و درخواست به «در حال بررسی» منتقل شد.");
            return "redirect:/warehouse/requests/" + id + "/sheet";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/warehouse/requests?status=PENDING";
        }
    }

    /** برگه‌ی چاپ درخواست (بدون تغییر داده؛ فقط نمایش و print). */
    @GetMapping("/requests/{id}/sheet")
    public String printSheet(@PathVariable Long id, Model model) {
        EquipmentRequest request = equipmentRequestService.getRequestById(id);
        model.addAttribute("request", request);
        // کلید آیتم فعال منو؛ عبارت شرطی (ternary) داخل ‎~{...}‎ در Thymeleaf تفسیر نمی‌شود
        model.addAttribute("activeKey", sectionOf(request.getStatus()));
        // دکمه‌ی «بازگشت» به همان فهرستی برگردد که برگه از آن باز شده است
        model.addAttribute("backStatus", request.getStatus().name());
        return "warehouse/print-sheet";
    }

    // ---------- تایید ارسال / ارسال مجدد ----------

    @PostMapping("/requests/{id}/dispatch")
    public String dispatch(@PathVariable Long id,
                           @AuthenticationPrincipal CustomUserDetails me,
                           RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "تایید ارسال ثبت شد؛ درخواست به «ارسال‌شده‌ها» منتقل شد.",
                () -> equipmentRequestService.confirmDispatch(id, userService.getUserById(me.getId())),
                "IN_REVIEW");
    }

    @PostMapping("/requests/{id}/resend")
    public String resend(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails me,
                         RedirectAttributes redirectAttributes) {
        return runAction(id, redirectAttributes, "ارسال مجدد ثبت شد؛ درخواست دوباره در «ارسال‌شده‌ها» قرار گرفت.",
                () -> equipmentRequestService.resend(id, userService.getUserById(me.getId())),
                "NOT_RECEIVED");
    }

    // ---------- موجودی انبار ----------

    /**
     * ثبت/تغییر قیمت واحد یک قلم توسط انباردار (در همان لیست موجودی).
     * قیمت صفر یعنی رایگان؛ منفی پذیرفته نمی‌شود.
     */
    @PostMapping("/inventory/{id}/price")
    public String updatePrice(@PathVariable Long id,
                              @RequestParam(required = false) BigDecimal price,
                              RedirectAttributes redirectAttributes) {
        try {
            Equipment equipment = equipmentService.updatePrice(id, price);
            redirectAttributes.addFlashAttribute("successMessage",
                    "قیمت «" + equipment.getName() + "» ثبت شد"
                    + (equipment.isPayable() ? "." : " (رایگان)."));
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/warehouse/inventory";
    }

    @GetMapping("/inventory")
    public String inventory(Model model) {
        model.addAttribute("equipments", equipmentService.getAllEquipments());
        model.addAttribute("active", "warehouse-inventory");
        return "warehouse/inventory";
    }

    // ---------- کمکی ----------

    private Map<String, Long> counts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (EquipmentRequestStatus status : List.of(EquipmentRequestStatus.PENDING,
                EquipmentRequestStatus.IN_REVIEW, EquipmentRequestStatus.DISPATCHED,
                EquipmentRequestStatus.NOT_RECEIVED, EquipmentRequestStatus.RECEIVED)) {
            counts.put(status.name(), equipmentRequestService.countByStatus(status));
        }
        return counts;
    }

    private static String sectionOf(EquipmentRequestStatus status) {
        return switch (status) {
            case PENDING -> "warehouse-pending";
            case IN_REVIEW -> "warehouse-review";
            case DISPATCHED -> "warehouse-sent";
            case RECEIVED -> "warehouse-received";
            default -> "warehouse-not-received";
        };
    }

    private String runAction(Long id, RedirectAttributes redirectAttributes, String okMessage,
                             Runnable action, String backStatus) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("successMessage", okMessage);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/warehouse/requests?status=" + backStatus;
    }
}
