package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PharmacyReceiptItem {
    private String productName;
    private String genericName;
    private String strength;
    private String dosageForm;
    private Integer quantity;
    private String packageUnit;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;
    private BigDecimal profit;
    private String batchNumber;
    private LocalDate expiryDate;
    private Boolean prescriptionRequired;
}
