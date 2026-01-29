package com.example.munyaka.DTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PharmacyDebtorDTO {

    /**
     * Virtual ID for frontend table rendering
     * (not persisted in DB)
     */
    private Long id;

    private String customerName;
    private String customerPhone;

    /**
     * Sum of all unpaid balances for this customer
     */
    private BigDecimal totalDebt;

    /**
     * Date of the most recent sale (yyyy-MM-dd)
     */
    private String lastSaleDate;

    /**
     * OVERDUE | PENDING
     */
    private String paymentStatus;

    /**
     * All pending sales for this debtor
     */
    private List<PharmacySaleDTO> sales;
}
