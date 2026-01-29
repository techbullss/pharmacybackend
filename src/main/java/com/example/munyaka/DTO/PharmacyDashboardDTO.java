package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PharmacyDashboardDTO {
    private PharmacyStats pharmacyStats;
    private List<PharmacyActivity> recentActivities;
    private List<TopMedication> topMedications;
    private List<CategoryDistribution> categoryDistribution;
    private QuickStats quickStats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PharmacyStats {
        private BigDecimal totalRevenue;
        private BigDecimal todayRevenue;
        private BigDecimal monthlyRevenue;
        private BigDecimal weeklyRevenue;
        private Double revenueChange;
        private BigDecimal inventoryValue;
        private Integer lowStockItems;
        private Integer nearExpiryItems;
        private Integer expiredItems;
        private Integer totalProducts;
        private Integer totalCustomers;
        private Integer todayCustomers;
        private List<MonthlyBreakdown> monthlyBreakdown;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlyBreakdown {
        private String date;
        private BigDecimal sales;
        private Integer transactions;
        private Integer customers;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PharmacyActivity {
        private String type; // sale, restock, alert, expiry
        private String message;
        private String details;
        private BigDecimal amount;
        private String time;
        private String status; // completed, pending, warning
        private LocalDateTime timestamp;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopMedication {
        private String drugName;
        private String genericName;
        private String category;
        private Integer totalSold;
        private BigDecimal totalRevenue;
        private BigDecimal averagePrice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryDistribution {
        private String category;
        private Long count;
        private BigDecimal value;
        private Double percentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuickStats {
        private Integer todayTransactions;
        private Integer todayCustomers;
        private BigDecimal averageTransactionValue;
        private BigDecimal highestSale;
        private Integer outOfStockItems;
        private Integer totalSuppliers;
        private BigDecimal otcRevenue;
        private BigDecimal prescriptionRevenue;
    }
}