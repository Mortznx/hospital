package com.morteza.hospital.service;

import com.morteza.hospital.dto.EquipmentSearchResult;
import com.morteza.hospital.entity.Equipment;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.EquipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * کاتالوگ تجهیزات (فعلاً فقط خواندن + جست‌وجو).
 * <p>
 * موجودی انبار و مدیریت اقلام، همراه با نقش «انباردار»، در دور بعدی اضافه می‌شود؛
 * این سرویس فقط کاری را انجام می‌دهد که فرم «درخواست تجهیزات» پرستار لازم دارد.
 */
@Service
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;

    public EquipmentService(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = equipmentRepository;
    }

    public Equipment getEquipmentById(Long id) {
        return equipmentRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Equipment", id));
    }

    /** جست‌وجوی نام برای ویجت AJAX؛ کمتر از ۲ نویسه نتیجه‌ای ندارد. */
    public List<EquipmentSearchResult> search(String query) {
        if (query == null || query.trim().length() < 2) {
            return List.of();
        }
        return equipmentRepository
                .findTop20ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(query.trim())
                .stream()
                .map(e -> new EquipmentSearchResult(e.getId(), e.getName(), e.getUnit()))
                .toList();
    }

    /**
     * ثبت/تغییر قیمت واحد یک قلم توسط انباردار (یا مدیر).
     * قیمت صفر یعنی «رایگان»؛ منفی پذیرفته نمی‌شود.
     */
    @Transactional
    public Equipment updatePrice(Long id, BigDecimal price) {
        Equipment equipment = getEquipmentById(id);
        equipment.updatePrice(price);
        return equipment;
    }

    public List<Equipment> getActiveEquipments() {
        return equipmentRepository.findByActiveTrueOrderByNameAsc();
    }

    /** همه‌ی اقلام برای صفحه‌ی «موجودی انبار» (شامل غیرفعال‌ها). */
    public List<Equipment> getAllEquipments() {
        return equipmentRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(Equipment::getName))
                .toList();
    }
}
