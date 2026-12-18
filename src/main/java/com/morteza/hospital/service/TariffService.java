package com.morteza.hospital.service;

import com.morteza.hospital.dto.TariffDTO;
import com.morteza.hospital.entity.Tariff;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.TariffRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * تعرفه‌های پایه: تنها مدیر سیستم آن‌ها را تعیین/تغییر می‌دهد
 * (صفحه‌ی {@code /finance/tariffs}) و همه‌ی محاسبات خودکار صورت‌حساب از همین‌جا خوانده می‌شود.
 */
@Service
@Transactional(readOnly = true)
public class TariffService {

    /** ویزیت سرپایی — هنگام ثبت نوبت */
    public static final String VISIT = "VISIT";
    /** پایه‌ی بستری — هنگام بستری کردن بیمار */
    public static final String ADMISSION_BASE = "ADMISSION_BASE";
    /** اقامت شبانه‌ی بستری — هر شب */
    public static final String INPATIENT_DAY = "INPATIENT_DAY";

    /** کدهای سیستمی؛ عنوان/مبلغشان تغییرپذیر است ولی کدشان ثابت می‌ماند. */
    public static final List<String> SYSTEM_CODES = List.of(VISIT, ADMISSION_BASE, INPATIENT_DAY);

    private final TariffRepository tariffRepository;

    public TariffService(TariffRepository tariffRepository) {
        this.tariffRepository = tariffRepository;
    }

    public List<Tariff> getAllTariffs() {
        return tariffRepository.findAllByOrderByCodeAsc();
    }

    public Tariff getTariffById(Long id) {
        return tariffRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Tariff", id));
    }

    /**
     * مبلغ یک تعرفه برای محاسبه؛ تعرفه‌ی ناموجود یا غیرفعال = صفر
     * (یعنی آن هزینه اصلاً روی صورت‌حساب نمی‌آید).
     */
    public BigDecimal amountOf(String code) {
        if (code == null || code.isBlank()) {
            return BigDecimal.ZERO;
        }
        return tariffRepository.findByCodeAndActiveTrue(code.trim().toUpperCase())
                .map(Tariff::getAmount)
                .orElse(BigDecimal.ZERO);
    }

    public boolean isSystemCode(String code) {
        return code != null && SYSTEM_CODES.contains(code.trim().toUpperCase());
    }

    @Transactional
    public Tariff createTariff(TariffDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("tariff must not be null");
        }
        String code = dto.code() == null ? null : dto.code().trim().toUpperCase();
        if (tariffRepository.existsByCode(code)) {
            throw new DuplicateResourceException("تعرفه‌ای با کد «" + code + "» از قبل وجود دارد.");
        }
        try {
            return tariffRepository.save(new Tariff(code, dto.title(), dto.amount()));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("تعرفه‌ای با کد «" + code + "» از قبل وجود دارد.");
        }
    }

    /** فقط عنوان و مبلغ تغییر می‌کند؛ کد تعرفه (کلید محاسبات) دست‌نخورده می‌ماند. */
    @Transactional
    public Tariff updateTariff(Long id, TariffDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("tariff must not be null");
        }
        Tariff existing = getTariffById(id);
        existing.updateTariff(dto.title(), dto.amount());
        return existing;
    }

    @Transactional
    public void deactivateTariff(Long id) {
        getTariffById(id).deactivate();
    }

    @Transactional
    public void activateTariff(Long id) {
        getTariffById(id).activate();
    }
}