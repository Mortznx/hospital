package com.morteza.hospital.service;

import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.entity.EquipmentRequestItem;
import com.morteza.hospital.entity.Nurse;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.EquipmentRequestStatus;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.EquipmentRequestRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * درخواست تجهیزات: ثبت توسط پرستار، و چرخه‌ی کامل انبار.
 * <p>
 * <b>نکته‌ی موجودی:</b> موجودی انبار فقط در لحظه‌ی «پرینت» انباردار کم می‌شود
 * ({@link #printAndDecreaseStock}). اگر برای یکی از اقلام موجودی کافی نباشد،
 * هیچ چیز تغییر نمی‌کند و پیام فارسی برمی‌گردد (موجودی هرگز منفی نمی‌شود).
 */
@Service
@Transactional(readOnly = true)
public class EquipmentRequestService {

    private final EquipmentRequestRepository requestRepository;
    private final PatientRepository patientRepository;
    private final EquipmentService equipmentService;
    private final NurseService nurseService;
    private final ChargingService chargingService;

    public EquipmentRequestService(EquipmentRequestRepository requestRepository,
                                   PatientRepository patientRepository,
                                   EquipmentService equipmentService,
                                   NurseService nurseService,
                                   ChargingService chargingService) {
        this.requestRepository = requestRepository;
        this.patientRepository = patientRepository;
        this.equipmentService = equipmentService;
        this.nurseService = nurseService;
        this.chargingService = chargingService;
    }

    /** یک ردیف درخواست: کدام تجهیزات، چه تعداد. */
    public record Line(Long equipmentId, int quantity) {
    }

    // ---------- ثبت توسط پرستار ----------

    /**
     * ثبت درخواست تجهیزات برای یک بیمار توسط پرستارِ واردشده.
     *
     * @param nurseUsername نام کاربری پرستار (بخش درخواست‌دهنده از پروفایل او گرفته می‌شود)
     * @param lines         ردیف‌های درخواست؛ ردیف‌های بدون تجهیزات رد می‌شوند
     */
    @Transactional
    public EquipmentRequest createRequest(Long patientId, String nurseUsername, List<Line> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("حداقل یک قلم تجهیزات را انتخاب کنید.");
        }
        Nurse nurse = nurseService.findByUsername(nurseUsername);
        if (nurse == null) {
            throw new IllegalStateException("حساب شما به هیچ پرستاری متصل نیست.");
        }
        if (nurse.getDepartment() == null) {
            throw new IllegalStateException("برای ثبت درخواست، بخش پرستار باید مشخص باشد.");
        }
        Patient patient = patientRepository.findById(Ids.require(patientId, "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));

        EquipmentRequest request = new EquipmentRequest(patient, nurse, nurse.getDepartment());
        for (Line line : lines) {
            if (line == null || line.equipmentId() == null) {
                continue;
            }
            if (line.quantity() < 1) {
                throw new IllegalArgumentException("تعداد درخواستی هر قلم باید حداقل ۱ باشد.");
            }
            request.addItem(equipmentService.getEquipmentById(line.equipmentId()), line.quantity());
        }
        if (request.getItems().isEmpty()) {
            throw new IllegalArgumentException("حداقل یک قلم تجهیزات را انتخاب کنید.");
        }
        return requestRepository.save(request);
    }

    // ---------- چرخه‌ی انبار ----------

    /**
     * پرینت درخواست توسط انباردار: موجودی اقلام کم می‌شود و درخواست از
     * «بررسی‌نشده» به «در حال بررسی» می‌رود.
     * <p>
     * اگر موجودی کافی نباشد هیچ تغییری انجام نمی‌شود (نه موجودی، نه وضعیت).
     */
    @Transactional
    public EquipmentRequest printAndDecreaseStock(Long requestId, User warehouseUser) {
        EquipmentRequest request = getRequestById(requestId);
        if (!request.isPending()) {
            throw new IllegalStateException("فقط درخواست‌های «بررسی‌نشده» قابل پرینت‌اند.");
        }
        // ابتدا همه‌ی اقلام بررسی می‌شوند تا در صورت کسری، هیچ موجودی‌ای کم نشود
        List<String> shortages = new ArrayList<>();
        for (EquipmentRequestItem item : request.getItems()) {
            var equipment = item.getEquipment();
            if (!equipment.hasStockFor(item.getQuantity())) {
                shortages.add("«" + equipment.getName() + "» (موجودی: " + equipment.getStockQuantity()
                        + "، نیاز: " + item.getQuantity() + ")");
            }
        }
        if (!shortages.isEmpty()) {
            throw new IllegalStateException("پرینت انجام نشد؛ موجودی انبار کافی نیست: "
                    + String.join("، ", shortages));
        }
        request.getItems().forEach(item -> item.getEquipment().decreaseStock(item.getQuantity()));
        request.markPrinted(warehouseUser);
        return request;
    }

    /** تایید ارسال توسط انبار (در حال بررسی → ارسال‌شده). */
    @Transactional
    public EquipmentRequest confirmDispatch(Long requestId, User warehouseUser) {
        EquipmentRequest request = getRequestById(requestId);
        request.confirmDispatch(warehouseUser);
        return request;
    }

    /** ارسال مجدد بعد از «عدم دریافت» (عدم دریافت → ارسال‌شده). */
    @Transactional
    public EquipmentRequest resend(Long requestId, User warehouseUser) {
        EquipmentRequest request = getRequestById(requestId);
        request.confirmResend(warehouseUser);
        return request;
    }

    // ---------- تاییدهای سمت بخش ----------

    /**
     * نتیجه‌ی «تایید دریافت»: درخواست + مبلغی که روی صورت‌حساب بیمار ثبت شد.
     *
     * @param chargedAmount جمع هزینه‌ی اقلامِ قیمت‌دار ({@code ZERO} = رایگان یا بدون صورت‌حساب باز)
     */
    public record ReceiptResult(EquipmentRequest request, BigDecimal chargedAmount) {
    }

    /** تایید دریافت توسط کاربر بخش (ارسال‌شده → دریافت‌شده). */
    @Transactional
    public EquipmentRequest confirmReceipt(Long requestId, User departmentUser) {
        return confirmReceiptAndCharge(requestId, departmentUser).request();
    }

    /**
     * تایید دریافت + ثبت هزینه‌ی تجهیزات روی صورت‌حساب بیمار.
     * <p>
     * هزینه در همین لحظه (تحویل واقعی) روی صورت‌حسابِ باز بیمار قفل می‌شود؛
     * اقلام با قیمت صفر رایگان‌اند و ردیفی نمی‌سازند. اگر بیمار صورت‌حسابِ باز
     * نداشته باشد، دریافت ثبت می‌شود ولی مبلغی شارژ نمی‌شود ({@code ZERO}).
     */
    @Transactional
    public ReceiptResult confirmReceiptAndCharge(Long requestId, User departmentUser) {
        EquipmentRequest request = getRequestById(requestId);
        request.confirmReceipt(departmentUser);
        BigDecimal charged = chargingService.chargeEquipmentRequest(request);
        return new ReceiptResult(request, charged);
    }

    /** عدم دریافت توسط کاربر بخش (فقط بعد از مهلت ۱۰ دقیقه از تایید ارسال). */
    @Transactional
    public EquipmentRequest markNotReceived(Long requestId, User departmentUser) {
        EquipmentRequest request = getRequestById(requestId);
        request.markNotReceived(departmentUser, LocalDateTime.now());
        return request;
    }

    // ---------- خواندن ----------

    public EquipmentRequest getRequestById(Long id) {
        return requestRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("EquipmentRequest", id));
    }

    /** درخواست‌های خودِ یک پرستار (جدیدترین اول). */
    public List<EquipmentRequest> getRequestsOfNurse(Long nurseId) {
        return requestRepository.findByNurseIdOrderByRequestDateDesc(Ids.require(nurseId, "nurseId"));
    }

    public List<EquipmentRequest> getRequestsOfPatient(Long patientId) {
        return requestRepository.findByPatientIdOrderByRequestDateDesc(Ids.require(patientId, "patientId"));
    }

    /** فهرست انبار بر اساس وضعیت (قدیمی‌ترین اول). */
    public List<EquipmentRequest> getRequestsByStatus(EquipmentRequestStatus status) {
        return requestRepository.findByStatusOrderByRequestDateAsc(status);
    }

    public long countByStatus(EquipmentRequestStatus status) {
        return requestRepository.countByStatus(status);
    }

    /** همه‌ی درخواست‌های یک بخش (صفحه‌ی «درخواست‌های بخش»). */
    public List<EquipmentRequest> getRequestsOfDepartment(Long departmentId) {
        return requestRepository.findByDepartmentIdOrderByRequestDateDesc(
                Ids.require(departmentId, "departmentId"));
    }
}
