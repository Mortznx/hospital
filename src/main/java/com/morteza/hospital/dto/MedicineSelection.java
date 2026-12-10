package com.morteza.hospital.dto;

/** انتخاب دارو در فرم ثبت پرونده (به ازای هر ردیف دارو). */
public record MedicineSelection(Long medicineId, Integer quantity, String notes) {
}
