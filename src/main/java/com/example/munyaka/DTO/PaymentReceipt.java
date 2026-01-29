package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentReceipt {
    private String receiptNumber;
    private String customerName;
    private String customerPhone;
    private LocalDate paymentDate;
    private String paymentMethod;
    private BigDecimal totalAmount;
    private List<PaymentRecord> processedPayments;
}

