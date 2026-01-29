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
public class PharmacySaleEditRequest {
    private String customerName;
    private String customerPhone;
    private PatientInfoDTO patientInfo;
    private String paymentMethod;
    private String saleDate;
    private BigDecimal paidAmount;
    private Boolean prescriptionVerified;
    private String note;
    private List<PharmacySaleItemRequest> items;
}

