package com.example.munyaka.repository;

import com.example.munyaka.tables.PharmacySale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PharmacySaleRepository extends JpaRepository<PharmacySale, Long> {

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false")
    Page<PharmacySale> findAllActive(Pageable pageable);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false AND s.id = :id")
    Optional<PharmacySale> findActiveById(@Param("id") Long id);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false AND s.saleDate BETWEEN :start AND :end")
    Page<PharmacySale> findActiveBySaleDateBetween(
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            Pageable pageable);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false AND s.saleDate BETWEEN :start AND :end")
    List<PharmacySale> findAllActiveBySaleDateBetween(
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = true")
    Page<PharmacySale> findAllDeleted(Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE PharmacySale s SET s.isDeleted = true, s.deletedAt = CURRENT_DATE WHERE s.id = :id")
    void softDelete(@Param("id") Long id);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false AND s.balanceDue > 0")
    List<PharmacySale> findActivePendingSales();

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false AND s.customerPhone = :phone AND s.balanceDue > 0")
    List<PharmacySale> findActiveByCustomerPhoneAndBalanceDueGreaterThan(
            @Param("phone") String phone,
            @Param("balance") BigDecimal balance);

    @Query("SELECT SUM(s.grandTotal) FROM PharmacySale s WHERE s.isDeleted = false")
    BigDecimal getTotalSalesAmount();

    @Query("SELECT SUM(s.grandTotal) FROM PharmacySale s WHERE s.isDeleted = false AND s.saleDate BETWEEN :start AND :end")
    BigDecimal getSalesAmountByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT SUM(s.balanceDue) FROM PharmacySale s WHERE s.isDeleted = false AND s.paymentStatus = 'PENDING'")
    BigDecimal getTotalDebtAmount();

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false ORDER BY s.saleDate DESC LIMIT 10")
    List<PharmacySale> findTop10RecentSales();
    @Query("SELECT COUNT(DISTINCT s.customerPhone) FROM PharmacySale s WHERE s.isDeleted = false")
    Integer countDistinctCustomers();

    @Query("SELECT COUNT(DISTINCT s.customerPhone) FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false")
    Integer countCustomersBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT s.saleDate, SUM(s.grandTotal), COUNT(s), COUNT(DISTINCT s.customerPhone) " +
            "FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY s.saleDate ORDER BY s.saleDate")
    List<Object[]> getDailySalesBreakdown(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT d.drugName, d.genericName, d.category, " +
            "SUM(si.quantity), SUM(si.total) " +
            "FROM PharmacySale s JOIN s.items si JOIN si.drug d " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY d.drugName, d.genericName, d.category " +
            "ORDER BY SUM(si.quantity) DESC")
    List<Object[]> getTopMedications(@Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate);

    // Overload with limit
    @Query("SELECT d.drugName, d.genericName, d.category, " +
            "SUM(si.quantity), SUM(si.total) " +
            "FROM PharmacySale s JOIN s.items si JOIN si.drug d " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY d.drugName, d.genericName, d.category " +
            "ORDER BY SUM(si.quantity) DESC")
    List<Object[]> getTopMedications(@Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate,
                                     @Param("limit") int limit);

    @Query("SELECT MAX(s.grandTotal) FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false")
    BigDecimal getHighestSale(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(s) FROM PharmacySale s WHERE s.isDeleted = false")
    Integer countAllSales();
    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM PharmacySale s WHERE s.isDeleted = false")
    BigDecimal getTotalRevenue();

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false")
    BigDecimal getRevenueBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    // With limit
    @Query(value = "SELECT d.drug_name, d.generic_name, d.category, " +
            "SUM(psi.quantity), SUM(psi.total) " +
            "FROM pharmacy_sale ps " +
            "JOIN pharmacy_sale_item psi ON ps.id = psi.sale_id " +
            "JOIN drugs d ON psi.drug_id = d.id " +
            "WHERE ps.sale_date BETWEEN :startDate AND :endDate AND ps.is_deleted = false " +
            "GROUP BY d.drug_name, d.generic_name, d.category " +
            "ORDER BY SUM(psi.quantity) DESC " +
            "LIMIT :limit", nativeQuery = true)
    List<Object[]> getTopMedicationsWithLimit(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("limit") int limit);



    @Query("SELECT COUNT(s) FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false")
    Integer countSalesBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT s.saleDate, SUM(s.grandTotal), COUNT(s) " +
            "FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY s.saleDate ORDER BY s.saleDate")
    List<Object[]> getDailyRevenue(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT s.paymentMethod, SUM(s.grandTotal), COUNT(s) " +
            "FROM PharmacySale s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY s.paymentMethod")
    List<Object[]> getRevenueByPaymentMethod(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT d.category, SUM(si.total), COUNT(si) " +
            "FROM PharmacySale s JOIN s.items si JOIN si.drug d " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false " +
            "GROUP BY d.category ORDER BY SUM(si.total) DESC")
    List<Object[]> getRevenueByCategory(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM PharmacySale s " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.isDeleted = false AND s.prescriptionVerified = true")
    BigDecimal getPrescriptionRevenue(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT s FROM PharmacySale s WHERE s.isDeleted = false ORDER BY s.saleDate DESC, s.createdAt DESC")
    List<PharmacySale> findRecentSales(Pageable pageable);
}