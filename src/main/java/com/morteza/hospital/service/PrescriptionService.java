package com.morteza.hospital.service;

import com.morteza.hospital.dto.MedicineSelection;
import com.morteza.hospital.entity.MedicalRecord;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.MedicalRecordRepository;
import com.morteza.hospital.repository.MedicineRepository;
import com.morteza.hospital.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class PrescriptionService {

    /** تعداد پیش‌فرض داروی هر قلم. */
    public static final int DEFAULT_QUANTITY = 10;

    private final PrescriptionRepository prescriptionRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final MedicineRepository medicineRepository;
    private final ChargingService chargingService;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                               MedicalRecordRepository medicalRecordRepository,
                               MedicineRepository medicineRepository,
                               ChargingService chargingService) {
        this.prescriptionRepository = prescriptionRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.medicineRepository = medicineRepository;
        this.chargingService = chargingService;
    }

    /**
     * ساخت نسخه‌ی نهایی‌شده همراه با اقلامش در همان تراکنشِ ثبت پرونده.
     * فقط وقتی فراخوانی می‌شود که حداقل یک دارو انتخاب شده باشد.
     * اعتبارسنجی هر قلم (وجود دارو، فعال بودن، مثبت بودن تعداد و اجباری بودن توضیحات)
     * قبل از ذخیره انجام می‌شود؛ در صورت خطا همه‌چیز (از جمله خودِ پرونده) برمی‌گردد.
     */
    @Transactional
    public Prescription createFinalizedWithItems(MedicalRecord record, List<MedicineSelection> items) {
        if (record == null) {
            throw new IllegalArgumentException("record must not be null");
        }
        List<MedicineSelection> cleaned = new ArrayList<>();
        if (items != null) {
            for (int i = 0; i < items.size(); i++) {
                MedicineSelection sel = items.get(i);
                if (sel == null) {
                    continue;
                }
                Long medId = sel.medicineId();
                Integer qty = sel.quantity() == null ? DEFAULT_QUANTITY : sel.quantity();
                String notes = sel.notes() == null ? "" : sel.notes().trim();
                boolean emptyRow = medId == null && notes.isBlank();
                if (emptyRow) {
                    continue;   // ردیف کاملاً خالی نادیده گرفته می‌شود
                }
                if (medId == null) {
                    throw new IllegalArgumentException("ردیف " + (i + 1) + ": دارویی انتخاب نشده است.");
                }
                if (qty <= 0) {
                    throw new IllegalArgumentException("ردیف " + (i + 1) + ": تعداد دارو باید بزرگ‌تر از صفر باشد.");
                }
                if (notes.isBlank()) {
                    throw new IllegalArgumentException("ردیف " + (i + 1) + ": توضیحات دارو اجباری است.");
                }
                cleaned.add(new MedicineSelection(medId, qty, notes));
            }
        }
        if (cleaned.isEmpty()) {
            return null;   // بدون نسخه (دارویی تجویز نشده)
        }
        Prescription prescription = new Prescription(record, null);
        for (MedicineSelection sel : cleaned) {
            Medicine medicine = medicineRepository.findById(sel.medicineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Medicine", sel.medicineId()));
            // سازنده فعال بودن دارو را هم بررسی می‌کند؛ addItem نهایی نبودن نسخه را.
            prescription.addItem(new PrescriptionItem(medicine, sel.quantity(), sel.notes()));
        }
        prescription.finalizePrescription();
        Prescription saved = prescriptionRepository.save(prescription);
        // تجویز ⇒ قیمت داروها (همان لحظه، قفل‌شده) روی صورت‌حسابِ باز بیمار
        chargingService.chargePrescription(saved);
        return saved;
    }

    /**
     * چاپ نسخه توسط داروخانه: فقط یک بار موجودی هر قلم کم می‌شود.
     * اگر موجودی یکی از داروها کافی نباشد، هیچ چیز کم نمی‌شود (تراکنش برمی‌گردد).
     */
    @Transactional
    public Prescription printPrescription(Long id, String username) {
        // اول ردیف نسخه قفل می‌شود: چاپ هم‌زمانِ یک نسخه سریال می‌شود و چاپ دوم
        // بعد از commit اولی، printed=true را می‌بیند و بدون کسر موجودی خطا می‌دهد.
        Prescription prescription = prescriptionRepository.findByIdForPrint(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Prescription", id));
        if (prescription.isPrinted()) {
            throw new IllegalStateException("این نسخه قبلاً چاپ شده است.");
        }
        // مجموع تعداد هر دارو (یک نسخه می‌تواند دو ردیف برای یک دارو داشته باشد)
        Map<Long, Integer> totals = new LinkedHashMap<>();
        for (PrescriptionItem item : prescription.getItems()) {
            totals.merge(item.getMedicine().getId(), item.getQuantity(), Integer::sum);
        }
        // قفل داروها به ترتیب ثابت (شناسه) ← جلوگیری از deadlock
        Map<Long, Medicine> locked = new LinkedHashMap<>();
        totals.keySet().stream().sorted().forEach(medId -> {
            Medicine m = medicineRepository.findByIdForLocking(medId)
                    .orElseThrow(() -> new ResourceNotFoundException("Medicine", medId));
            if (m.getStockQuantity() < totals.get(medId)) {
                throw new IllegalStateException(String.format(
                        "موجودی «%s» کافی نیست (موجود: %d، موردنیاز: %d).",
                        m.getName(), m.getStockQuantity(), totals.get(medId)));
            }
            locked.put(medId, m);
        });
        locked.forEach((medId, m) -> m.decreaseStock(totals.get(medId)));
        prescription.markPrinted(username);
        return prescription;
    }

    public Prescription getPrescriptionById(Long id) {
        return prescriptionRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Prescription", id));
    }

    /** پیش‌فرض نمایش برای فهرست؛ جدیدترین اول. */
    public List<Prescription> getAllPrescriptions() {
        return prescriptionRepository.findAllByOrderByPrescriptionDateDesc();
    }

    public List<Prescription> getPrescriptionsByMedicalRecord(Long recordId) {
        if (medicalRecordRepository.findById(Ids.require(recordId, "recordId")).isEmpty()) {
            throw new ResourceNotFoundException("MedicalRecord", recordId);
        }
        return prescriptionRepository.findByMedicalRecordId(recordId);
    }
}