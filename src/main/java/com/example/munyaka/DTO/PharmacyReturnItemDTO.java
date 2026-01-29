package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PharmacyReturnItemDTO {
    private Long productId;
    private Integer quantity;
    private String reason;
    private String condition;
    private Boolean patientSafety;
    private Boolean restockable;
}

