package com.example.munyaka.tables;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "drugs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Drug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Basic Information
    @Column(name = "drug_name", nullable = false)
    private String drugName;

    @Column(name = "brand_name")
    private String brandName;

    @Column(name = "generic_name", nullable = false)
    private String genericName;

    @Column(name = "category", nullable = false)
    private String category;

    @Column(name = "drug_type")
    private String drugType;

    @Column(name = "dosage_form", nullable = false)
    private String dosageForm;

    @Column(name = "strength", nullable = false)
    private String strength;

    @Column(name = "strength_unit")
    private String strengthUnit;

    @Column(name = "package_size")
    private Integer packageSize;

    @Column(name = "package_unit")
    private String packageUnit;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "therapeutic_class")
    private String therapeuticClass;

    // Manufacturer and Supplier
    @Column(name = "manufacturer", nullable = false)
    private String manufacturer;

    @Column(name = "supplier")
    private String supplier;
    @Column(name = "cost_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "selling_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "wholesale_price", precision = 10, scale = 2)
    private BigDecimal wholesalePrice;
    // Pricing Information


    @Column(name = "insurance_covered")
    private Boolean insuranceCovered = false;

    @Column(name = "nhif_code")
    private String nhifCode;

    // Inventory Information
    @Column(name = "batch_number", nullable = false)
    private String batchNumber;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "manufacturing_date")
    private LocalDate manufacturingDate;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @Column(name = "reorder_level")
    private Integer reorderLevel = 10;

    @Column(name = "critical_level")
    private Integer criticalLevel = 5;

    @Column(name = "location_in_pharmacy")
    private String locationInPharmacy;

    // Medical Information (Stored as JSON or separate tables)
    @Column(name = "indications", length = 2000)
    private String indications; // JSON array stored as string

    @Column(name = "contraindications", length = 2000)
    private String contraindications;

    @Column(name = "side_effects", length = 2000)
    private String sideEffects;

    @Column(name = "precautions", length = 2000)
    private String precautions;

    @Column(name = "drug_interactions", length = 2000)
    private String drugInteractions;

    // Dosage Information
    @Column(name = "adult_dosage", length = 500)
    private String adultDosage;

    @Column(name = "pediatric_dosage", length = 500)
    private String pediatricDosage;

    @Column(name = "geriatric_dosage", length = 500)
    private String geriatricDosage;

    @Column(name = "renal_dose_adjustment", length = 500)
    private String renalDoseAdjustment;

    @Column(name = "hepatic_dose_adjustment", length = 500)
    private String hepaticDoseAdjustment;

    @Column(name = "administration_route")
    private String administrationRoute;

    @Column(name = "administration_instructions", length = 1000)
    private String administrationInstructions;

    @Column(name = "frequency")
    private String frequency;

    @Column(name = "duration")
    private String duration;

    @Column(name = "max_daily_dose")
    private String maxDailyDose;

    // Storage & Regulatory
    @Column(name = "storage_conditions")
    private String storageConditions;

    @Column(name = "shelf_life")
    private Integer shelfLife;

    @Column(name = "shelf_life_unit")
    private String shelfLifeUnit;

    @Column(name = "prescription_required")
    private Boolean prescriptionRequired = true;

    @Column(name = "schedule")
    private String schedule;

    @Column(name = "regulatory_status")
    private String regulatoryStatus;

    @Column(name = "nda_number")
    private String ndaNumber;

    @Column(name = "pcpb_number")
    private String pcpbNumber;

    // Additional Information
    @Column(name = "barcode")
    private String barcode;

    @Column(name = "ndc_code")
    private String ndcCode;

    @Column(name = "atc_code")
    private String atcCode;

    // Status & Audit
    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "expiry_status")
    @Enumerated(EnumType.STRING)
    private ExpiryStatus expiryStatus = ExpiryStatus.SAFE;

    @Column(name = "stock_status")
    @Enumerated(EnumType.STRING)
    private StockStatus stockStatus = StockStatus.IN_STOCK;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Enums
    public enum ExpiryStatus {
        SAFE, NEAR_EXPIRY, EXPIRED
    }

    public enum StockStatus {
        IN_STOCK, LOW_STOCK, OUT_OF_STOCK
    }

    // Helper methods
    public void updateExpiryStatus() {
        long daysUntilExpiry = java.time.temporal.ChronoUnit.DAYS.between(
                LocalDate.now(), this.expiryDate
        );

        if (daysUntilExpiry <= 0) {
            this.expiryStatus = ExpiryStatus.EXPIRED;
        } else if (daysUntilExpiry <= 90) {
            this.expiryStatus = ExpiryStatus.NEAR_EXPIRY;
        } else {
            this.expiryStatus = ExpiryStatus.SAFE;
        }
    }

    public void updateStockStatus() {
        if (this.stockQuantity <= 0) {
            this.stockStatus = StockStatus.OUT_OF_STOCK;
        } else if (this.stockQuantity <= this.criticalLevel) {
            this.stockStatus = StockStatus.LOW_STOCK;
        } else {
            this.stockStatus = StockStatus.IN_STOCK;
        }
    }
}
