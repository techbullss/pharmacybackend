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
public class PharmacySaleItemRequest {
    private Long productId;
    private String name;
    private String strength;
    private String dosageForm;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal discountAmount;
    private BigDecimal total;
    private String batchNumber;
    private LocalDate expiryDate;
    private Boolean prescriptionRequired;
}
