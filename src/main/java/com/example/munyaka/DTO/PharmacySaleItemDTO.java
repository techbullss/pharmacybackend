package com.example.munyaka.DTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PharmacySaleItemDTO {
    private Long id;
    private Long productId;
    private String name;
    private String genericName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal discountAmount;
    private BigDecimal total;
    private String strength;
    private String dosageForm;
    private String batchNumber;
    private String expiryDate;
    private Boolean prescriptionRequired;
    private BigDecimal profit;
}

