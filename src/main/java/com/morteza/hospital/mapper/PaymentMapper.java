package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.PaymentResponseDTO;
import com.morteza.hospital.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponseDTO toResponse(Payment p) {
        return new PaymentResponseDTO(
                p.getId(), p.getInvoice().getId(), p.getInvoice().getPatient().getFullName(),
                p.getAmount(), p.getPaymentDate(), p.getPaymentMethod(), p.getTransactionReference());
    }
}