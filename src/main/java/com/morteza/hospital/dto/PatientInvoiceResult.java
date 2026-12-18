package com.morteza.hospital.dto;

import com.morteza.hospital.entity.Invoice;

/**
 * نتیجه‌ی «باز کردن صورت‌حساب بیمار» تا کنترلر بتواند پیام درست بدهد:
 * یا ردیف تازه ساخته شد، یا صورت‌حسابِ موجود باز شد، یا صورت‌حسابِ لغوشده بازگشایی شد.
 */
public record PatientInvoiceResult(Invoice invoice, boolean created, boolean reopened) {
}
