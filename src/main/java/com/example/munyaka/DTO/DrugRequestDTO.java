package com.example.munyaka.DTO;



import com.example.munyaka.tables.Drug;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrugRequestDTO {

    // Basic Information
    @NotBlank(message = "Drug name is required")
    private String drugName;

    private String brandName;

    @NotBlank(message = "Generic name is required")
    private String genericName;

    @NotBlank(message = "Category is required")
    private String category;

    private String drugType = "Allopathic";

    @NotBlank(message = "Dosage form is required")
    private String dosageForm;

    @NotBlank(message = "Strength is required")
    private String strength;

    private String strengthUnit = "mg";

    @Min(value = 1, message = "Package size must be at least 1")
    private Integer packageSize = 1;

    private String packageUnit = "tablets";

    private String description;

    private String therapeuticClass;

    @NotBlank(message = "Manufacturer is required")
    private String manufacturer;

    private String supplier;

    // Pricing Information
    @NotNull(message = "Cost price is required")
    @Positive(message = "Cost price must be positive")
    private BigDecimal costPrice;

    @NotNull(message = "Selling price is required")
    @Positive(message = "Selling price must be positive")
    private BigDecimal sellingPrice;

    private BigDecimal wholesalePrice;

    private Boolean insuranceCovered = false;

    private String nhifCode;

    // Inventory Information
    @NotBlank(message = "Batch number is required")
    private String batchNumber;

    @NotNull(message = "Expiry date is required")
    @Future(message = "Expiry date must be in the future")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    @PastOrPresent(message = "Manufacturing date must be in the past or present")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate manufacturingDate;

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    @Min(value = 0, message = "Reorder level cannot be negative")
    private Integer reorderLevel = 10;

    @Min(value = 0, message = "Critical level cannot be negative")
    private Integer criticalLevel = 5;

    private String locationInPharmacy = "Shelf A1";

    // Medical Information (as lists)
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
    private String storageConditions = "Store below 25°C";
    private Integer shelfLife = 24;
    private String shelfLifeUnit = "months";
    private Boolean prescriptionRequired = true;
    private String schedule = "POM";
    private String regulatoryStatus = "Approved";
    private String ndaNumber;
    private String pcpbNumber;

    // Additional Information
    private String barcode;
    private String ndcCode;
    private String atcCode;
    private Boolean isActive = true;

    // Helper method to convert to entity
    public Drug toEntity() {
        Drug drug = Drug.builder()
                .drugName(this.drugName)
                .brandName(this.brandName)
                .genericName(this.genericName)
                .category(this.category)
                .drugType(this.drugType)
                .dosageForm(this.dosageForm)
                .strength(this.strength)
                .strengthUnit(this.strengthUnit)
                .packageSize(this.packageSize)
                .packageUnit(this.packageUnit)
                .description(this.description)
                .therapeuticClass(this.therapeuticClass)
                .manufacturer(this.manufacturer)
                .supplier(this.supplier)
                .costPrice(this.costPrice)
                .sellingPrice(this.sellingPrice)
                .wholesalePrice(this.wholesalePrice)
                .insuranceCovered(this.insuranceCovered)
                .nhifCode(this.nhifCode)
                .batchNumber(this.batchNumber)
                .expiryDate(this.expiryDate)
                .manufacturingDate(this.manufacturingDate)
                .stockQuantity(this.stockQuantity)
                .reorderLevel(this.reorderLevel)
                .criticalLevel(this.criticalLevel)
                .locationInPharmacy(this.locationInPharmacy)
                .adultDosage(this.adultDosage)
                .pediatricDosage(this.pediatricDosage)
                .geriatricDosage(this.geriatricDosage)
                .renalDoseAdjustment(this.renalDoseAdjustment)
                .hepaticDoseAdjustment(this.hepaticDoseAdjustment)
                .administrationRoute(this.administrationRoute)
                .administrationInstructions(this.administrationInstructions)
                .frequency(this.frequency)
                .duration(this.duration)
                .maxDailyDose(this.maxDailyDose)
                .storageConditions(this.storageConditions)
                .shelfLife(this.shelfLife)
                .shelfLifeUnit(this.shelfLifeUnit)
                .prescriptionRequired(this.prescriptionRequired)
                .schedule(this.schedule)
                .regulatoryStatus(this.regulatoryStatus)
                .ndaNumber(this.ndaNumber)
                .pcpbNumber(this.pcpbNumber)
                .barcode(this.barcode)
                .ndcCode(this.ndcCode)
                .atcCode(this.atcCode)
                .isActive(this.isActive)
                .build();

        // Convert lists to JSON strings
        drug.setIndications(convertListToJson(this.indications));
        drug.setContraindications(convertListToJson(this.contraindications));
        drug.setSideEffects(convertListToJson(this.sideEffects));
        drug.setPrecautions(convertListToJson(this.precautions));
        drug.setDrugInteractions(convertListToJson(this.drugInteractions));

        // Update statuses
        drug.updateExpiryStatus();
        drug.updateStockStatus();

        return drug;
    }

    private String convertListToJson(List<String> list) {
        if (list == null || list.isEmpty()) {
            return "[]";
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
