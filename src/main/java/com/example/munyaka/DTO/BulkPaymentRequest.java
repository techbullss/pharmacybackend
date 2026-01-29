package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkPaymentRequest {
    private String customerName;
    private String customerPhone;
    private String paymentMethod;
    private List<PaymentRecord> payments;
    private String notes;
}
