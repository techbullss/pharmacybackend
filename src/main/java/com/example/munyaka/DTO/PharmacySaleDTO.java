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
public class PharmacySaleDTO {
    private Long id;
    private String customerName;
    private String customerPhone;
    private PatientInfoDTO patientInfo;
    private String saleDate;
    private BigDecimal totalAmount;
    private BigDecimal vatAmount;
    private BigDecimal grandTotal;
    private BigDecimal paidAmount;
    private BigDecimal changeAmount;
    private BigDecimal balanceDue;
    private String paymentMethod;
    private BigDecimal profit;
    private String paymentStatus;
    private String note;
    private Boolean prescriptionVerified;
    private Boolean isDeleted;
    private LocalDate deletedAt;
    private List<PharmacySaleItemDTO> items;
}

