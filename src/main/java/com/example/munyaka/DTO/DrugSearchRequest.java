package com.example.munyaka.DTO;


import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrugSearchRequest {

    private String keyword;
    private String category;
    private String manufacturer;
    private String supplier;
    private String expiryStatus;
    private String stockStatus;
    private Boolean insuranceCovered;
    private Boolean prescriptionRequired;
    private LocalDate expiryDateFrom;
    private LocalDate expiryDateTo;
    private Integer minStock;
    private Integer maxStock;
    private Double minPrice;
    private Double maxPrice;
    private String sortBy = "drugName";
    private String sortDirection = "ASC";
}