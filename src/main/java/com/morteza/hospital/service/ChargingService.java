package com.morteza.hospital.service;

import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.entity.Equipment;
import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.entity.EquipmentRequestItem;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.InvoiceItem;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.ChargeSource;
import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.repository.AdmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * «موتور شارژ خودکار صورت‌حساب».
 * <p>
 * قاعده‌ی کلی: <b>هیچ مبلغی در صورت‌حساب هارد‌کد نیست</b>؛ همه چیز از تعرفه‌های پایه
 * ({@link TariffService}) خوانده می‌شود که مدیر سیستم در {@code /finance/tariffs} تعیین می‌کند.
 * <ul>
 *   <li>ثبت نوبت ⇒ قلم «ویزیت» با تعرفه‌ی {@code VISIT}</li>
 *   <li>بستری کردن ⇒ قلم «پایه‌ی بستری» با تعرفه‌ی {@code ADMISSION_BASE}</li>
 *   <li>مشاهده‌ی صورت‌حساب در حین بستری ⇒ قلم «اقامت بستری — n شب» با تعرفه‌ی
 *       {@code INPATIENT_DAY} (هر ۲۴ ساعت شروع‌شده یک شب، حداقل یک شب) که با هر
 *       مشاهده <b>بازمحاسبه</b> می‌شود و قلم تکراری نمی‌سازد</li>
 *   <li>تجویز نسخه ⇒ برای هر دارو یک قلم با قیمت همان لحظه‌ی تجویز (قفل‌شده)</li>
 *   <li>تایید دریافت تجهیزات توسط بخش ⇒ برای هر قلمِ قیمت‌دار، یک ردیف با قیمت همان لحظه
 *       (اقلام با قیمت صفر = رایگان، ردیفی نمی‌سازند)</li>
 * </ul>
 * هر قلم خودکار، {@code source} و {@code referenceId} دارد؛ همین دو، کلید جلوگیری از
 * تکرار و بازمحاسبه‌اند.
 */
@Service
public class ChargingService {

    private final TariffService tariffService;
    private final InvoiceService invoiceService;
    private final AdmissionRepository admissionRepository;

    public ChargingService(TariffService tariffService,
                           InvoiceService invoiceService,
                           AdmissionRepository admissionRepository) {
        this.tariffService = tariffService;
        this.invoiceService = invoiceService;
        this.admissionRepository = admissionRepository;
    }

    // ---------- ۱) نوبت ----------

    /** ثبت نوبت ⇒ هزینه‌ی ویزیت سرپایی روی صورت‌حسابِ باز بیمار. */
    @Transactional
    public void chargeAppointment(Appointment appointment) {
        if (appointment == null) {
            return;
        }
        BigDecimal fee = tariffService.amountOf(TariffService.VISIT);
        if (fee.signum() <= 0) {
            return;
        }
        Invoice invoice = openInvoiceFor(appointment.getPatient().getId());
        if (invoice == null) {
            return;
        }
        upsert(invoice, ChargeSource.APPOINTMENT, appointment.getId(),
                "ویزیت — دکتر " + appointment.getDoctor().getFullName(), 1, fee);
    }

    // ---------- ۲) بستری ----------

    /** بستری کردن ⇒ مبلغ پایه‌ی بستری روی صورت‌حسابِ باز بیمار. */
    @Transactional
    public void chargeAdmissionBase(Admission admission) {
        if (admission == null) {
            return;
        }
        BigDecimal base = tariffService.amountOf(TariffService.ADMISSION_BASE);
        if (base.signum() <= 0) {
            return;
        }
        Invoice invoice = openInvoiceFor(admission.getPatient().getId());
        if (invoice == null) {
            return;
        }
        upsert(invoice, ChargeSource.ADMISSION, admission.getId(),
                "پایه‌ی بستری", 1, base);
    }

    // ---------- ۳) اقامت شبانه ----------

    /**
     * بازمحاسبه‌ی هزینه‌ی اقامت روی <b>همین صورت‌حسابی که حسابدار باز کرده است</b>.
     * <p>
     * نکته‌ی مهم: این متد <b>هرگز صورت‌حساب تازه نمی‌سازد</b>. اگر صورت‌حساب بسته یا
     * لغوشده باشد هم هیچ کاری نمی‌کند. (نسخه‌ی قبلی برای بیمارِ دارای صورت‌حسابِ
     * تسویه‌شده یک صورت‌حساب خالی جدید می‌ساخت که هم داده‌ی زائد تولید می‌کرد و
     * هم در دیتابیس‌هایی که قید یکتایی قدیمی را دارند خطای ۵۰۰ می‌داد.)
     */
    @Transactional
    public void syncInpatientCharges(Long invoiceId) {
        Invoice invoice = invoiceService.getInvoiceById(Ids.require(invoiceId, "invoiceId"));
        syncOn(invoice);
    }

    private void syncOn(Invoice invoice) {
        if (invoice == null || invoice.isClosed() || invoice.getStatus() == InvoiceStatus.CANCELLED) {
            return;   // سند مالی بسته/لغوشده قابل تغییر نیست
        }
        BigDecimal dayRate = tariffService.amountOf(TariffService.INPATIENT_DAY);
        if (dayRate.signum() <= 0) {
            return;
        }
        List<Admission> active = admissionRepository
                .findByPatientIdAndStatusOrderByAdmissionDateDesc(
                        invoice.getPatient().getId(), AdmissionStatus.ADMITTED);
        for (Admission admission : active) {
            applyStayCharge(invoice, admission, dayRate);
        }
    }

    /**
     * محاسبه‌ی نهایی اقامت یک بستری (مثلاً بعد از ترخیص، با زمان ترخیص).
     * اگر بستری هنوز فعال باشد «تا همین لحظه» حساب می‌شود.
     */
    @Transactional
    public void syncInpatientCharge(Admission admission) {
        if (admission == null) {
            return;
        }
        BigDecimal dayRate = tariffService.amountOf(TariffService.INPATIENT_DAY);
        if (dayRate.signum() <= 0) {
            return;
        }
        Invoice latest = invoiceService.getPatientInvoices(admission.getPatient().getId())
                .stream()
                .max(java.util.Comparator.comparing(Invoice::getId))
                .orElse(null);
        if (latest == null || latest.isClosed() || latest.getStatus() == InvoiceStatus.CANCELLED) {
            return;
        }
        applyStayCharge(latest, admission, dayRate);
    }

    private void applyStayCharge(Invoice invoice, Admission admission, BigDecimal dayRate) {
        int nights = countNights(admission);
        upsert(invoice, ChargeSource.INPATIENT_DAYS, admission.getId(),
                "اقامت بستری — " + nights + " شب", nights, dayRate);
    }

    /**
     * تعداد شب‌ها: هر ۲۴ ساعتِ شروع‌شده یک شب، حداقل یک شب.
     * مبنا برای بستریِ فعال «همین لحظه» و برای ترخیص‌شده «زمان ترخیص» است.
     */
    public int countNights(Admission admission) {
        LocalDateTime start = admission.getAdmissionDate();
        LocalDateTime end = admission.getDischargeDate() != null
                ? admission.getDischargeDate()
                : LocalDateTime.now();
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 0) {
            minutes = 0;
        }
        return (int) Math.max(1, (minutes + 1439) / 1440);
    }

    // ---------- ۴) نسخه ----------

    /** تجویز نسخه ⇒ برای هر دارو یک قلم با قیمت لحظه‌ی تجویز (قفل‌شده). */
    @Transactional
    public void chargePrescription(Prescription prescription) {
        if (prescription == null || prescription.getItems().isEmpty()) {
            return;
        }
        Invoice invoice = openInvoiceFor(prescription.getMedicalRecord().getPatient().getId());
        if (invoice == null) {
            return;
        }
        if (hasSource(invoice, ChargeSource.PRESCRIPTION, prescription.getId())) {
            return;   // قبلاً شارژ شده است
        }
        for (PrescriptionItem item : prescription.getItems()) {
            BigDecimal unitPrice = item.getMedicine().getPrice() == null
                    ? BigDecimal.ZERO
                    : item.getMedicine().getPrice();
            if (unitPrice.signum() <= 0) {
                continue;   // داروی بدون قیمت
            }
            String description = "دارو: " + item.getMedicine().getName()
                    + " (" + item.getQuantity() + " " + item.getMedicine().getUnit() + ")";
            InvoiceItem charge = new InvoiceItem(description, item.getQuantity(), unitPrice,
                    ChargeSource.PRESCRIPTION, prescription.getId());
            invoice.addItem(charge);
        }
    }

    // ---------- ۵) تجهیزات ----------

    /**
     * «تایید دریافت» تجهیزات توسط بخش ⇒ هزینه‌ی اقلامِ قیمت‌دار روی صورت‌حسابِ باز بیمار.
     * <p>
     * هر ردیف درخواست، یک ردیف صورت‌حساب با منشأ {@link ChargeSource#EQUIPMENT} و
     * مرجع {@code requestItemId} می‌شود؛ بنابراین تکراری ساخته نمی‌شود و اگر قیمت بعداً
     * عوض شود، مبلغِ همین ردیف قفل‌شده باقی می‌ماند (صورت‌حسابِ قبلی دست نمی‌خورد).
     *
     * @return جمع مبلغی که به صورت‌حساب اضافه/به‌روز شد ({@code ZERO} یعنی چیزی شارژ نشد)
     */
    @Transactional
    public BigDecimal chargeEquipmentRequest(EquipmentRequest request) {
        if (request == null || request.getItems().isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (request.getPatient() == null) {
            return BigDecimal.ZERO;
        }
        Invoice invoice = openInvoiceFor(request.getPatient().getId());
        if (invoice == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (EquipmentRequestItem item : request.getItems()) {
            Equipment equipment = item.getEquipment();
            if (equipment == null || !equipment.isPayable()) {
                continue;   // قلم رایگان: هیچ ردیفی روی صورت‌حساب نمی‌آید
            }
            BigDecimal unitPrice = equipment.getPrice();
            String description = "تجهیزات: " + equipment.getName()
                    + (equipment.getUnit() == null ? "" : " (" + equipment.getUnit() + ")");
            upsert(invoice, ChargeSource.EQUIPMENT, item.getId(), description,
                    item.getQuantity(), unitPrice);
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return total;
    }

    // ---------- کمکی ----------

    /** صورت‌حسابِ بازِ بیمار؛ اگر بسته/لغوشده بود یا نبود، صورت‌حساب تازه باز می‌شود. */
    private Invoice openInvoiceFor(Long patientId) {
        Invoice invoice = invoiceService.openPatientInvoice(patientId).invoice();
        if (invoice.getStatus() == InvoiceStatus.CANCELLED || invoice.isClosed()) {
            return null;   // سند مالی بسته قابل تغییر نیست
        }
        return invoice;
    }

    private boolean hasSource(Invoice invoice, ChargeSource source, Long referenceId) {
        return invoice.getItems().stream()
                .anyMatch(i -> i.getSource() == source
                        && Objects.equals(i.getReferenceId(), referenceId));
    }

    /** اگر قلمِ همین منبع/مرجع هست به‌روزش می‌کند، وگرنه اضافه می‌کند (بدون تکرار). */
    private void upsert(Invoice invoice, ChargeSource source, Long referenceId,
                        String description, int quantity, BigDecimal unitPrice) {
        InvoiceItem existing = invoice.getItems().stream()
                .filter(i -> i.getSource() == source
                        && Objects.equals(i.getReferenceId(), referenceId))
                .findFirst()
                .orElse(null);
        if (existing == null) {
            invoice.addItem(new InvoiceItem(description, quantity, unitPrice, source, referenceId));
            return;
        }
        existing.applySystemCharge(description, quantity, unitPrice);
    }
}
