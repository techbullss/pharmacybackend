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
public class PharmacySaleRequest {
    private String customerName;
    private String customerPhone;
    private PatientInfoDTO patientInfo;
    private String paymentMethod;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal changeAmount;
    private String note;
    private Boolean prescriptionVerified;
    private List<PharmacySaleItemRequest> items;
}
