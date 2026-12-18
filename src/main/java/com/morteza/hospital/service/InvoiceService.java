package com.morteza.hospital.service;

import com.morteza.hospital.dto.InvoiceItemDTO;
import com.morteza.hospital.dto.PatientInvoiceResult;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.InvoiceItem;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.InvoiceRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class InvoiceService {

    /** وضعیت‌هایی که «صورت‌حسابِ باز» حساب می‌شوند؛ در هر لحظه فقط یکی از این‌ها برای هر بیمار. */
    private static final Collection<InvoiceStatus> OPEN_STATUSES =
            List.of(InvoiceStatus.DRAFT, InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID);

    private final InvoiceRepository invoiceRepository;
    private final PatientRepository patientRepository;
    private final AdmissionRepository admissionRepository;
    private final PatientService patientService;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          PatientRepository patientRepository,
                          AdmissionRepository admissionRepository,
                          PatientService patientService) {
        this.invoiceRepository = invoiceRepository;
        this.patientRepository = patientRepository;
        this.admissionRepository = admissionRepository;
        this.patientService = patientService;
    }

    /**
     * صورت‌حساب بیمار را برای «مراجعه‌ی جاری» باز می‌کند:
     * <ol>
     *   <li>اگر صورت‌حسابِ <b>باز</b> دارد (DRAFT/ISSUED/PARTIALLY_PAID) همان برگردانده می‌شود؛</li>
     *   <li>وگرنه اگر آخرین صورت‌حسابش <b>لغوشده و بدون پرداخت</b> است، همان بازگشایی می‌شود؛</li>
     *   <li>وگرنه (تسویه‌شده یا لغوشده‌ی دارای پرداخت) یک صورت‌حساب <b>تازه</b> ساخته می‌شود و
     *       تاریخچه‌ی قبلی دست‌نخورده می‌ماند.</li>
     * </ol>
     * ردیف بیمار با قفل بدبینانه خوانده می‌شود تا دو درخواست هم‌زمان دو صورت‌حساب باز نسازند.
     */
    @Transactional
    public PatientInvoiceResult openPatientInvoice(Long patientId) {
        Patient patient = patientRepository.findWithLockById(Ids.require(patientId, "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));

        Optional<Invoice> open = invoiceRepository
                .findFirstByPatientIdAndStatusInOrderByIdDesc(patient.getId(), OPEN_STATUSES);
        if (open.isPresent()) {
            return new PatientInvoiceResult(open.get(), false, false);
        }

        Optional<Invoice> latest = invoiceRepository.findFirstByPatientIdOrderByIdDesc(patient.getId());
        if (latest.isPresent()
                && latest.get().getStatus() == InvoiceStatus.CANCELLED
                && latest.get().getPayments().isEmpty()) {
            latest.get().reopen();   // لغوشده‌ی بی‌پرداخت: همان ردیف به پیش‌نویس برمی‌گردد
            return new PatientInvoiceResult(latest.get(), false, true);
        }
        return new PatientInvoiceResult(invoiceRepository.saveAndFlush(new Invoice(patient)), true, false);
    }

    /**
     * ترخیص بیمارِ این صورت‌حساب: فقط وقتی صورت‌حساب کاملاً تسویه شده باشد.
     * پس از ترخیص، بستری فعال پایان می‌یابد و تخت آزاد می‌شود؛ بنابراین بیمار از فهرست
     * بیماران بستریِ بخش بیرون می‌رود، ولی صورت‌حساب (و کل تاریخچه) باقی می‌ماند.
     * <p>
     * اگر داده‌ی قدیمی برای یک بیمار بیش از یک بستری فعال داشته باشد، همه بسته می‌شوند
     * (وگرنه بیمار در فهرست بخش می‌ماند).
     * <p>
     * در پایان، صورت‌حساب <b>بسته</b> می‌شود (closedAt): دیگر قلم جدید نمی‌گیرد و دکمه‌ی
     * ترخیص برایش نمایش داده نمی‌شود؛ فقط برای مشاهده/چاپ می‌ماند.
     * <p>
     * پرونده‌ی بیمار هم <b>غیرفعال</b> می‌شود تا از «بیماران فعال» و شمارش‌های داشبورد بیرون برود
     * (اطلاعات و سابقه‌اش می‌ماند). اگر نوبتِ آینده داشته باشد، فعال می‌ماند چون هنوز باید بیاید.
     * با ثبت دوباره‌ی همان کد ملی، همان پرونده خودکار فعال می‌شود.
     */
    @Transactional
    public Invoice dischargePatient(Long invoiceId) {
        Invoice invoice = getInvoiceById(Ids.require(invoiceId, "invoiceId"));
        if (invoice.getStatus() != InvoiceStatus.PAID) {
            throw new IllegalStateException(
                    "ترخیص فقط بعد از پرداخت کامل صورت‌حساب ممکن است (وضعیت فعلی: "
                            + invoice.getStatus() + ").");
        }
        List<Admission> activeAdmissions = admissionRepository
                .findByPatientIdAndStatusOrderByAdmissionDateDesc(
                        invoice.getPatient().getId(), AdmissionStatus.ADMITTED);
        if (activeAdmissions.isEmpty()) {
            throw new IllegalStateException(
                    "این بیمار در این لحظه بستری نیست؛ قبلاً ترخیص شده است.");
        }
        LocalDateTime now = LocalDateTime.now();
        for (Admission admission : activeAdmissions) {
            admission.discharge(now);
        }
        if (!invoice.isClosed()) {
            invoice.close();   // صورت‌حساب این مراجعه تمام شد: فقط مشاهده/چاپ
        }

        // پرونده از «بیماران فعال» بیرون می‌رود؛ مگر نوبت آینده‌ای داشته باشد که هنوز باید بیاید
        patientService.deactivateIfOutOfCare(invoice.getPatient().getId());
        return invoice;
    }

    /**
     * بستن صورت‌حساب/صورت‌حساب‌های <b>تسویه‌شده</b>ی بیمار (اگر چنین چیزی هست).
     * از مسیر ترخیصِ صفحه‌ی بستری صدا زده می‌شود تا نتیجه‌اش با ترخیص از صفحه‌ی
     * صورت‌حساب یکی باشد. صورت‌حساب تسویه‌نشده دست‌نخورده می‌ماند (بدهی باز است).
     */
    @Transactional
    public void closePaidInvoicesOf(Long patientId) {
        Long id = Ids.require(patientId, "patientId");
        for (Invoice invoice : invoiceRepository.findByPatientId(id)) {
            if (invoice.getStatus() == InvoiceStatus.PAID && !invoice.isClosed()) {
                invoice.close();
            }
        }
    }

    /**
     * بستنِ صورت‌حساب‌های تسویه‌شده‌ای که مراجعه‌ی بستری‌شان تمام شده است:
     * بیمار نه بستریِ فعال دارد و نه ... (شرط: سابقه‌ی ترخیص داشته باشد).
     * <p>
     * برای بیمار <b>سرپایی</b> (که هرگز بستری نشده) کاری نمی‌کند؛ صورت‌حساب تسویه‌شده‌ی
     * سرپایی باز می‌ماند تا در صورت نیاز قلم بگیرد.
     */
    @Transactional
    public void closePaidInvoicesIfOutOfCare(Long patientId) {
        Long id = Ids.require(patientId, "patientId");
        if (admissionRepository.existsByPatientIdAndStatus(id, AdmissionStatus.ADMITTED)) {
            return;   // هنوز بستری است
        }
        if (!admissionRepository.existsByPatientIdAndStatus(id, AdmissionStatus.DISCHARGED)) {
            return;   // هرگز بستری نشده (سرپایی)
        }
        closePaidInvoicesOf(id);
    }

    /** آیا بیمار در این لحظه بستریِ فعال دارد؟ (پایه‌ی نمایش دکمه‌ی ترخیص) */
    public boolean hasActiveAdmission(Long patientId) {
        return admissionRepository.existsByPatientIdAndStatus(
                Ids.require(patientId, "patientId"), AdmissionStatus.ADMITTED);
    }

    /**
     * آیا از این صورت‌حساب می‌توان بیمار را ترخیص کرد؟
     * فقط دو شرط: <b>تسویه‌شده</b> باشد و بیمار <b>هنوز بستری</b> باشد.
     * (به `closedAt` کاری ندارد تا داده‌ی قدیمی/اصلاح‌شده دکمه را پنهان نکند.)
     */
    public boolean canDischarge(Long invoiceId) {
        Invoice invoice = getInvoiceById(Ids.require(invoiceId, "invoiceId"));
        return invoice.getStatus() == InvoiceStatus.PAID
                && hasActiveAdmission(invoice.getPatient().getId());
    }

    public Invoice getInvoiceById(Long id) {
        return invoiceRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }

    public List<Invoice> getPatientInvoices(Long patientId) {
        if (!patientRepository.existsById(Ids.require(patientId, "patientId"))) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return invoiceRepository.findByPatientId(patientId);
    }

    @Transactional
    public Invoice addInvoiceItem(Long invoiceId, InvoiceItemDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        Invoice invoice = getInvoiceById(invoiceId);
        // سازنده قلم ورودی را اعتبارسنجی می‌کند و addItem فقط در DRAFT اجازه می‌دهد
        invoice.addItem(new InvoiceItem(dto.description(), dto.quantity(), dto.unitPrice()));
        return invoice;
    }

    @Transactional
    public Invoice removeInvoiceItem(Long invoiceId, Long itemId) {
        Invoice invoice = getInvoiceById(invoiceId);
        Ids.require(itemId, "itemId");
        InvoiceItem item = invoice.getItems().stream()
                .filter(i -> itemId.equals(i.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("InvoiceItem", itemId));
        invoice.removeItem(item);
        return invoice;
    }

    public BigDecimal calculateInvoiceTotal(Long invoiceId) {
        return getInvoiceById(invoiceId).calculateTotalAmount();
    }

    /** اضافه‌ی من: نهایی کردن صورت‌حساب (DRAFT به ISSUED). */
    @Transactional
    public Invoice issueInvoice(Long invoiceId) {
        Invoice invoice = getInvoiceById(invoiceId);
        invoice.issue();
        return invoice;
    }

    @Transactional
    public Invoice cancelInvoice(Long invoiceId) {
        Invoice invoice = getInvoiceById(invoiceId);
        invoice.cancel(); // متد cancel() همان است که برای CANCELLED نوشتیم
        return invoice;
    }
    
    public Page<Invoice> getAllInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable);
    }

    public List<Invoice> getInvoicesByStatus(InvoiceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status must not be null");
        }
        return invoiceRepository.findByStatus(status);
    }
}