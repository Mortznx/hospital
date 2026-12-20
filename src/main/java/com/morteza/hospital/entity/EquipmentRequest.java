package com.morteza.hospital.entity;

import com.morteza.hospital.enums.EquipmentRequestStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * درخواست تجهیزات ثبت‌شده توسط پرستار برای یک بیمار.
 * <p>
 * حاوی: پرستار درخواست‌دهنده، بخش درخواست‌دهنده، تاریخ درخواست، بیمار و فهرست اقلام.
 * <p>
 * چرخه‌ی کامل (همه در همین کلاس، کنترلرها فقط صدا می‌زنند):
 * <ol>
 *   <li><b>PENDING</b> — پرستار ثبت کرده؛ در فهرست «بررسی‌نشده»ی انباردار.</li>
 *   <li>{@link #markPrinted(User)} — انباردار پرینت می‌گیرد ⇒ <b>IN_REVIEW</b>
 *       (کاهش موجودی در سرویس انجام می‌شود، چون به کاتالوگ تجهیزات نیاز دارد).</li>
 *   <li>{@link #confirmDispatch(User)} — تایید ارسال انبار ⇒ <b>DISPATCHED</b>.</li>
 *   <li>{@link #confirmReceipt(User)} — تایید دریافت بخش ⇒ <b>RECEIVED</b>.</li>
 *   <li>{@link #markNotReceived(User, LocalDateTime)} — عدم دریافت توسط بخش
 *       (فقط بعد از {@link #NOT_RECEIVED_GRACE} از تایید ارسال) ⇒ <b>NOT_RECEIVED</b>.</li>
 *   <li>{@link #confirmResend(User)} — ارسال مجدد انبار ⇒ برگشت به <b>DISPATCHED</b>
 *       با زمان ارسال جدید (پنجره‌ی ۱۰ دقیقه از نو شروع می‌شود).</li>
 * </ol>
 */
@Entity
@Table(name = "equipment_requests")
public class EquipmentRequest {

    /** مهلت «عدم دریافت»: بخش تا این مدت نمی‌تواند عدم دریافت بزند (فرصت رسیدن محموله). */
    public static final Duration NOT_RECEIVED_GRACE = Duration.ofMinutes(10);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** بیماری که تجهیزات برای او درخواست شده است. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    /** پرستار درخواست‌دهنده. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nurse_id", nullable = false, updatable = false)
    private Nurse nurse;

    /** بخش درخواست‌دهنده (بخش پرستار در لحظه‌ی ثبت؛ بعداً تغییر نمی‌کند). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, updatable = false)
    private Department department;

    @Column(name = "request_date", nullable = false, updatable = false)
    private LocalDateTime requestDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EquipmentRequestStatus status = EquipmentRequestStatus.PENDING;

    /** پرینت انباردار (اولین قدم انبار). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "printed_by")
    private User printedBy;

    @Column(name = "printed_at")
    private LocalDateTime printedAt;

    /** تایید ارسال توسط انبار. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dispatched_by")
    private User dispatchedBy;

    @Column(name = "dispatched_at")
    private LocalDateTime dispatchedAt;

    /** تایید دریافت توسط کاربر بخش (پذیرشِ همان بخش). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivered_by")
    private User deliveredBy;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    /** زمان اعلام «عدم دریافت» توسط بخش. */
    @Column(name = "not_received_at")
    private LocalDateTime notReceivedAt;

    /** تعداد ارسال‌ها (۱ = اولین ارسال؛ با هر ارسال مجدد یکی زیاد می‌شود). */
    @Column(name = "dispatch_count", nullable = false)
    private Integer dispatchCount = 0;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EquipmentRequestItem> items = new ArrayList<>();

    @Version
    private Long version;

    /** الزامی برای JPA */
    protected EquipmentRequest() {
    }

    public EquipmentRequest(Patient patient, Nurse nurse, Department department) {
        if (patient == null || nurse == null || department == null) {
            throw new IllegalArgumentException("patient, nurse and department must not be null");
        }
        this.patient = patient;
        this.nurse = nurse;
        this.department = department;
        this.requestDate = LocalDateTime.now();
        this.status = EquipmentRequestStatus.PENDING;
        this.dispatchCount = 0;
    }

    // ---------- منطق دامنه ----------

    /** افزودن یک قلم؛ فقط تا زمانی که انباردار هنوز پرینت نگرفته باشد. */
    public EquipmentRequestItem addItem(Equipment equipment, int quantity) {
        if (status != EquipmentRequestStatus.PENDING) {
            throw new IllegalStateException("درخواست پس از پرینت انبار قابل تغییر نیست.");
        }
        if (equipment == null) {
            throw new IllegalArgumentException("equipment must not be null");
        }
        if (!equipment.isActive()) {
            throw new IllegalArgumentException("تجهیزات «" + equipment.getName() + "» غیرفعال است.");
        }
        EquipmentRequestItem item = new EquipmentRequestItem(this, equipment, quantity);
        items.add(item);
        return item;
    }

    /** پرینت انباردار: بررسی‌نشده → در حال بررسی (کاهش موجودی در سرویس انجام می‌شود). */
    public void markPrinted(User warehouseUser) {
        if (status == EquipmentRequestStatus.IN_REVIEW) {
            throw new IllegalStateException("این درخواست قبلاً پرینت شده است.");
        }
        if (status != EquipmentRequestStatus.PENDING) {
            throw new IllegalStateException("فقط درخواست‌های بررسی‌نشده قابل پرینت‌اند.");
        }
        this.printedBy = warehouseUser;
        this.printedAt = LocalDateTime.now();
        this.status = EquipmentRequestStatus.IN_REVIEW;
    }

    /** تایید ارسال توسط انبار: در حال بررسی → ارسال‌شده. */
    public void confirmDispatch(User warehouseUser) {
        if (status != EquipmentRequestStatus.IN_REVIEW) {
            throw new IllegalStateException("فقط درخواست‌های «در حال بررسی» قابل تایید ارسال‌اند.");
        }
        this.dispatchedBy = warehouseUser;
        this.dispatchedAt = LocalDateTime.now();
        this.dispatchCount = (dispatchCount == null ? 0 : dispatchCount) + 1;
        this.notReceivedAt = null;
        this.status = EquipmentRequestStatus.DISPATCHED;
    }

    /** تایید دریافت توسط بخش: ارسال‌شده → دریافت‌شده. */
    public void confirmReceipt(User departmentUser) {
        if (status != EquipmentRequestStatus.DISPATCHED) {
            throw new IllegalStateException("فقط درخواست‌های ارسال‌شده قابل تایید دریافت‌اند.");
        }
        if (departmentUser == null) {
            throw new IllegalArgumentException("departmentUser must not be null");
        }
        this.deliveredBy = departmentUser;
        this.deliveredAt = LocalDateTime.now();
        this.status = EquipmentRequestStatus.RECEIVED;
    }

    /**
     * اعلام «عدم دریافت» توسط بخش: ارسال‌شده → عدم دریافت.
     * فقط بعد از {@link #NOT_RECEIVED_GRACE} از تایید ارسال مجاز است.
     *
     * @param now زمان جاری (به‌صورت پارامتر تا در آزمون‌ها قابل کنترل باشد)
     */
    public void markNotReceived(User departmentUser, LocalDateTime now) {
        if (status != EquipmentRequestStatus.DISPATCHED) {
            throw new IllegalStateException("فقط درخواست‌های ارسال‌شده قابل «عدم دریافت» هستند.");
        }
        if (dispatchedAt != null && now.isBefore(dispatchedAt.plus(NOT_RECEIVED_GRACE))) {
            throw new IllegalStateException("ثبت «عدم دریافت» تا "
                    + NOT_RECEIVED_GRACE.toMinutes() + " دقیقه پس از تایید ارسال ممکن نیست.");
        }
        this.deliveredBy = departmentUser;
        this.notReceivedAt = now;
        this.status = EquipmentRequestStatus.NOT_RECEIVED;
    }

    /** ارسال مجدد توسط انبار: عدم دریافت → ارسال‌شده، با زمان ارسال جدید. */
    public void confirmResend(User warehouseUser) {
        if (status != EquipmentRequestStatus.NOT_RECEIVED) {
            throw new IllegalStateException("ارسال مجدد فقط برای درخواست‌های «عدم دریافت» ممکن است.");
        }
        this.dispatchedBy = warehouseUser;
        this.dispatchedAt = LocalDateTime.now();
        this.dispatchCount = (dispatchCount == null ? 0 : dispatchCount) + 1;
        this.deliveredBy = null;
        this.deliveredAt = null;
        this.notReceivedAt = null;
        this.status = EquipmentRequestStatus.DISPATCHED;
    }

    /** آیا الان می‌توان «عدم دریافت» زد؟ (برای فعال/غیرفعال کردن دکمه در قالب) */
    public boolean canMarkNotReceived(LocalDateTime now) {
        return status == EquipmentRequestStatus.DISPATCHED
                && dispatchedAt != null
                && !now.isBefore(dispatchedAt.plus(NOT_RECEIVED_GRACE));
    }

    public boolean isPending() {
        return status == EquipmentRequestStatus.PENDING;
    }

    public boolean isInReview() {
        return status == EquipmentRequestStatus.IN_REVIEW;
    }

    public boolean isDispatched() {
        return status == EquipmentRequestStatus.DISPATCHED;
    }

    public boolean isReceived() {
        return status == EquipmentRequestStatus.RECEIVED;
    }

    public boolean isNotReceived() {
        return status == EquipmentRequestStatus.NOT_RECEIVED;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public Nurse getNurse() { return nurse; }
    public Department getDepartment() { return department; }
    public LocalDateTime getRequestDate() { return requestDate; }
    public EquipmentRequestStatus getStatus() { return status; }
    public User getPrintedBy() { return printedBy; }
    public LocalDateTime getPrintedAt() { return printedAt; }
    public User getDispatchedBy() { return dispatchedBy; }
    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public User getDeliveredBy() { return deliveredBy; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public LocalDateTime getNotReceivedAt() { return notReceivedAt; }
    public Integer getDispatchCount() { return dispatchCount; }
    public List<EquipmentRequestItem> getItems() { return Collections.unmodifiableList(items); }

    @Override
    public String toString() {
        return "EquipmentRequest{id=" + id + ", status=" + status + ", items=" + items.size() + "}";
    }
}
