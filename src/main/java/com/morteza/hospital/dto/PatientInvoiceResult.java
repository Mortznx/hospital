package com.morteza.hospital.dto;

import com.morteza.hospital.entity.Invoice;


public record PatientInvoiceResult(Invoice invoice, boolean created, boolean reopened) {
}
