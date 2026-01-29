package com.example.munyaka.repository;

import com.example.munyaka.tables.Drug;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


public interface DrugRepository extends JpaRepository<Drug, Long> {

    // Basic queries
    Optional<Drug> findByDrugName(String drugName);
    Optional<Drug> findByBarcode(String barcode);
    Optional<Drug> findByNdcCode(String ndcCode);
    Optional<Drug> findByDrugNameAndBatchNumber(String drugName, String batchNumber);
    @Query("SELECT d FROM Drug d WHERE d.isActive = true ORDER BY (d.costPrice * d.stockQuantity) DESC LIMIT :limit")
    List<Drug> findTopValuableItems(@Param("limit") int limit);

    // Search queries
    @Query("SELECT d FROM Drug d WHERE " +
            "LOWER(d.drugName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.genericName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.brandName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.barcode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.ndcCode) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Drug> searchDrugs(@Param("keyword") String keyword);

    @Query("SELECT d FROM Drug d WHERE " +
            "LOWER(d.drugName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.genericName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.brandName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.barcode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.ndcCode) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<Drug> searchDrugs(@Param("keyword") String keyword, Pageable pageable);

    // Filter queries
    Page<Drug> findByCategory(String category, Pageable pageable);
    Page<Drug> findByManufacturer(String manufacturer, Pageable pageable);
    Page<Drug> findBySupplier(String supplier, Pageable pageable);
    Page<Drug> findByExpiryStatus(Drug.ExpiryStatus expiryStatus, Pageable pageable);
    Page<Drug> findByStockStatus(Drug.StockStatus stockStatus, Pageable pageable);
    Page<Drug> findByInsuranceCovered(Boolean insuranceCovered, Pageable pageable);
    Page<Drug> findByPrescriptionRequired(Boolean prescriptionRequired, Pageable pageable);

    // Advanced filter queries
    @Query("SELECT d FROM Drug d WHERE d.expiryDate BETWEEN :startDate AND :endDate")
    Page<Drug> findDrugsByExpiryDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    @Query("SELECT d FROM Drug d WHERE d.stockQuantity BETWEEN :minStock AND :maxStock")
    Page<Drug> findDrugsByStockRange(
            @Param("minStock") Integer minStock,
            @Param("maxStock") Integer maxStock,
            Pageable pageable);

    @Query("SELECT d FROM Drug d WHERE d.sellingPrice BETWEEN :minPrice AND :maxPrice")
    Page<Drug> findDrugsByPriceRange(
            @Param("minPrice") Double minPrice,
            @Param("maxPrice") Double maxPrice,
            Pageable pageable);

    // Expiry management queries
    @Query("SELECT d FROM Drug d WHERE d.expiryDate <= :date")
    List<Drug> findExpiredDrugs(@Param("date") LocalDate date);

    @Query("SELECT d FROM Drug d WHERE d.expiryDate BETWEEN :startDate AND :endDate")
    List<Drug> findDrugsExpiringBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // Stock management queries
    @Query("SELECT d FROM Drug d WHERE d.stockQuantity <= d.criticalLevel")
    List<Drug> findDrugsBelowCriticalLevel();

    @Query("SELECT d FROM Drug d WHERE d.stockQuantity <= d.reorderLevel")
    List<Drug> findDrugsBelowReorderLevel();

    @Query("SELECT d FROM Drug d WHERE d.stockQuantity = 0")
    List<Drug> findOutOfStockDrugs();

    // Statistics queries
    @Query("SELECT COUNT(d) FROM Drug d")
    Long countTotalDrugs();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.expiryStatus = 'EXPIRED'")
    Long countExpiredDrugs();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.expiryStatus = 'NEAR_EXPIRY'")
    Long countNearExpiryDrugs();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.stockStatus = 'OUT_OF_STOCK'")
    Long countOutOfStockDrugs();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.stockStatus = 'LOW_STOCK'")
    Long countLowStockDrugs();

    // Category statistics
    @Query("SELECT d.category, COUNT(d) FROM Drug d GROUP BY d.category")
    List<Object[]> countDrugsByCategory();

    // Manufacturer statistics
    @Query("SELECT d.manufacturer, COUNT(d) FROM Drug d GROUP BY d.manufacturer")
    List<Object[]> countDrugsByManufacturer();
    @Query("SELECT COALESCE(SUM(d.costPrice * d.stockQuantity), 0) FROM Drug d WHERE d.isActive = true")
    BigDecimal calculateTotalInventoryValue();

    // Stock Counts
    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.stockQuantity <= d.criticalLevel")
    Integer countLowStockItems();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.expiryDate <= :date AND d.expiryDate >= CURRENT_DATE")
    Integer countNearExpiryItems(@Param("date") LocalDate date);

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.expiryDate < CURRENT_DATE")
    Integer countExpiredItems();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true")
    Integer countActiveDrugs();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.stockQuantity > 0")
    Integer countInStockItems();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.stockQuantity = 0")
    Integer countOutOfStockItems();

    @Query("SELECT COUNT(d) FROM Drug d WHERE d.isActive = true AND d.expiryDate > CURRENT_DATE AND d.expiryDate > :date")
    Integer countSafeItems();

    // Category Distribution with Value
    @Query("SELECT d.category, COUNT(d), COALESCE(SUM(d.costPrice * d.stockQuantity), 0) " +
            "FROM Drug d WHERE d.isActive = true GROUP BY d.category ORDER BY COUNT(d) DESC")
    List<Object[]> getCategoryDistribution();

    // Value by Category
    @Query("SELECT d.category, COALESCE(SUM(d.costPrice * d.stockQuantity), 0) " +
            "FROM Drug d WHERE d.isActive = true GROUP BY d.category ORDER BY SUM(d.costPrice * d.stockQuantity) DESC")
    List<Object[]> getValueByCategory();

    // Alert Lists
    @Query("SELECT d FROM Drug d WHERE d.isActive = true AND d.stockQuantity <= d.criticalLevel ORDER BY d.stockQuantity ASC")
    List<Drug> findLowStockDrugs();

    @Query("SELECT d FROM Drug d WHERE d.isActive = true AND d.expiryDate <= :date AND d.expiryDate >= CURRENT_DATE ORDER BY d.expiryDate ASC")
    List<Drug> findNearExpiryDrugs(@Param("date") LocalDate date);

    @Query("SELECT d FROM Drug d WHERE d.isActive = true AND d.expiryDate < CURRENT_DATE ORDER BY d.expiryDate DESC")
    List<Drug> findExpiredDrugs();

    // Top Valuable Items (already exists, but adding for completeness)


    // Add paginated version if needed
    @Query("SELECT d FROM Drug d WHERE d.isActive = true ORDER BY (d.costPrice * d.stockQuantity) DESC")
    Page<Drug> findTopValuableItems(Pageable pageable);

    // Fast/Slow moving items (needs DrugDispensing entity)
    @Query("SELECT d.drugName, d.category, SUM(dd.quantity) as totalSold " +
            "FROM DrugDispensing dd JOIN dd.drug d " +
            "WHERE dd.dispensingDate >= :sinceDate " +
            "GROUP BY d.drugName, d.category " +
            "ORDER BY totalSold DESC")
    List<Object[]> findFastMovingItems(@Param("sinceDate") LocalDate sinceDate, Pageable pageable);

    // Simple active drugs by category for dropdowns
    @Query("SELECT DISTINCT d.category FROM Drug d WHERE d.isActive = true ORDER BY d.category")
    List<String> findAllActiveCategories();

    // Stock value by status
    @Query("SELECT d.stockStatus, COALESCE(SUM(d.costPrice * d.stockQuantity), 0) " +
            "FROM Drug d WHERE d.isActive = true GROUP BY d.stockStatus")
    List<Object[]> getInventoryValueByStockStatus();

    // Expiry value by status
    @Query("SELECT d.expiryStatus, COALESCE(SUM(d.costPrice * d.stockQuantity), 0) " +
            "FROM Drug d WHERE d.isActive = true GROUP BY d.expiryStatus")
    List<Object[]> getInventoryValueByExpiryStatus();

    // Monthly inventory value trend (if you have historical data)
    @Query("SELECT FUNCTION('MONTH', d.createdAt), FUNCTION('YEAR', d.createdAt), " +
            "COALESCE(SUM(d.costPrice * d.stockQuantity), 0) " +
            "FROM Drug d WHERE d.isActive = true " +
            "GROUP BY FUNCTION('MONTH', d.createdAt), FUNCTION('YEAR', d.createdAt) " +
            "ORDER BY FUNCTION('YEAR', d.createdAt), FUNCTION('MONTH', d.createdAt)")
    List<Object[]> getMonthlyInventoryTrend();

    // ==================== HELPER METHODS FOR FRONTEND ====================

    // For dashboard quick filters
    @Query("SELECT d FROM Drug d WHERE " +
            "(:category IS NULL OR d.category = :category) AND " +
            "(:stockStatus IS NULL OR d.stockStatus = :stockStatus) AND " +
            "(:expiryStatus IS NULL OR d.expiryStatus = :expiryStatus) AND " +
            "d.isActive = true")
    Page<Drug> findDrugsByFilters(
            @Param("category") String category,
            @Param("stockStatus") Drug.StockStatus stockStatus,
            @Param("expiryStatus") Drug.ExpiryStatus expiryStatus,
            Pageable pageable);

    // Search with multiple filters
    @Query("SELECT d FROM Drug d WHERE " +
            "(LOWER(d.drugName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(d.genericName) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
            "(:category IS NULL OR d.category = :category) AND " +
            "(:manufacturer IS NULL OR d.manufacturer = :manufacturer) AND " +
            "d.isActive = true")
    Page<Drug> searchDrugsWithFilters(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("manufacturer") String manufacturer,
            Pageable pageable);

    // Bulk update methods for dashboard sync
    @Query("UPDATE Drug d SET d.stockStatus = 'OUT_OF_STOCK' WHERE d.stockQuantity = 0 AND d.isActive = true")
    void updateOutOfStockStatus();

    @Query("UPDATE Drug d SET d.stockStatus = 'LOW_STOCK' WHERE d.stockQuantity <= d.criticalLevel AND d.stockQuantity > 0 AND d.isActive = true")
    void updateLowStockStatus();

    @Query("UPDATE Drug d SET d.expiryStatus = 'EXPIRED' WHERE d.expiryDate < CURRENT_DATE AND d.isActive = true")
    void updateExpiredStatus();

    @Query("UPDATE Drug d SET d.expiryStatus = 'NEAR_EXPIRY' WHERE d.expiryDate BETWEEN CURRENT_DATE AND :nearExpiryDate AND d.isActive = true")
    void updateNearExpiryStatus(@Param("nearExpiryDate") LocalDate nearExpiryDate);
}
