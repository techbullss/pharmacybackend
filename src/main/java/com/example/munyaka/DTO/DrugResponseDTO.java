package com.example.munyaka.DTO;
import com.example.munyaka.tables.Drug;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrugResponseDTO {

    private Long id;

    // Basic Information
    private String drugName;
    private String brandName;
    private String genericName;
    private String category;
    private String drugType;
    private String dosageForm;
    private String strength;
    private String strengthUnit;
    private Integer packageSize;
    private String packageUnit;
    private String description;
    private String therapeuticClass;
    private String manufacturer;
    private String supplier;

    // Pricing Information
    private BigDecimal costPrice;
    private BigDecimal sellingPrice;
    private BigDecimal wholesalePrice;
    private Boolean insuranceCovered;
    private String nhifCode;

    // Inventory Information
    private String batchNumber;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate manufacturingDate;

    private Integer stockQuantity;
    private Integer reorderLevel;
    private Integer criticalLevel;
    private String locationInPharmacy;

    // Medical Information
    private List<String> indications = new ArrayList<>();
    private List<String> contraindications = new ArrayList<>();
    private List<String> sideEffects = new ArrayList<>();
    private List<String> precautions = new ArrayList<>();
    private List<String> drugInteractions = new ArrayList<>();

    // Dosage Information
    private String adultDosage;
    private String pediatricDosage;
    private String geriatricDosage;
    private String renalDoseAdjustment;
    private String hepaticDoseAdjustment;
    private String administrationRoute;
    private String administrationInstructions;
    private String frequency;
    private String duration;
    private String maxDailyDose;

    // Storage & Regulatory
    private String storageConditions;
    private Integer shelfLife;
    private String shelfLifeUnit;
    private Boolean prescriptionRequired;
    private String schedule;
    private String regulatoryStatus;
    private String ndaNumber;
    private String pcpbNumber;

    // Additional Information
    private String barcode;
    private String ndcCode;
    private String atcCode;
    private Boolean isActive;

    // Status Information
    private String expiryStatus;
    private String stockStatus;
    private Long daysUntilExpiry;

    // Audit Information
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    // Static factory method
    public static DrugResponseDTO fromEntity(Drug drug) {
        DrugResponseDTO dto = DrugResponseDTO.builder()
                .id(drug.getId())
                .drugName(drug.getDrugName())
                .brandName(drug.getBrandName())
                .genericName(drug.getGenericName())
                .category(drug.getCategory())
                .drugType(drug.getDrugType())
                .dosageForm(drug.getDosageForm())
                .strength(drug.getStrength())
                .strengthUnit(drug.getStrengthUnit())
                .packageSize(drug.getPackageSize())
                .packageUnit(drug.getPackageUnit())
                .description(drug.getDescription())
                .therapeuticClass(drug.getTherapeuticClass())
                .manufacturer(drug.getManufacturer())
                .supplier(drug.getSupplier())
                .costPrice(drug.getCostPrice())
                .sellingPrice(drug.getSellingPrice())
                .wholesalePrice(drug.getWholesalePrice())
                .insuranceCovered(drug.getInsuranceCovered())
                .nhifCode(drug.getNhifCode())
                .batchNumber(drug.getBatchNumber())
                .expiryDate(drug.getExpiryDate())
                .manufacturingDate(drug.getManufacturingDate())
                .stockQuantity(drug.getStockQuantity())
                .reorderLevel(drug.getReorderLevel())
                .criticalLevel(drug.getCriticalLevel())
                .locationInPharmacy(drug.getLocationInPharmacy())
                .adultDosage(drug.getAdultDosage())
                .pediatricDosage(drug.getPediatricDosage())
                .geriatricDosage(drug.getGeriatricDosage())
                .renalDoseAdjustment(drug.getRenalDoseAdjustment())
                .hepaticDoseAdjustment(drug.getHepaticDoseAdjustment())
                .administrationRoute(drug.getAdministrationRoute())
                .administrationInstructions(drug.getAdministrationInstructions())
                .frequency(drug.getFrequency())
                .duration(drug.getDuration())
                .maxDailyDose(drug.getMaxDailyDose())
                .storageConditions(drug.getStorageConditions())
                .shelfLife(drug.getShelfLife())
                .shelfLifeUnit(drug.getShelfLifeUnit())
                .prescriptionRequired(drug.getPrescriptionRequired())
                .schedule(drug.getSchedule())
                .regulatoryStatus(drug.getRegulatoryStatus())
                .ndaNumber(drug.getNdaNumber())
                .pcpbNumber(drug.getPcpbNumber())
                .barcode(drug.getBarcode())
                .ndcCode(drug.getNdcCode())
                .atcCode(drug.getAtcCode())
                .isActive(drug.getIsActive())
                .expiryStatus(drug.getExpiryStatus().name())
                .stockStatus(drug.getStockStatus().name())
                .daysUntilExpiry(java.time.temporal.ChronoUnit.DAYS.between(
                        LocalDate.now(), drug.getExpiryDate()))
                .createdAt(drug.getCreatedAt())
                .updatedAt(drug.getUpdatedAt())
                .build();

        // Parse JSON strings to lists
        dto.setIndications(parseJsonToList(drug.getIndications()));
        dto.setContraindications(parseJsonToList(drug.getContraindications()));
        dto.setSideEffects(parseJsonToList(drug.getSideEffects()));
        dto.setPrecautions(parseJsonToList(drug.getPrecautions()));
        dto.setDrugInteractions(parseJsonToList(drug.getDrugInteractions()));

        return dto;
    }

    private static List<String> parseJsonToList(String json) {
        if (json == null || json.trim().isEmpty() || json.equals("[]")) {
            return new ArrayList<>();
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(
                    json,
                    new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}
            );
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
