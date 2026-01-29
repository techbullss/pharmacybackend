package com.example.munyaka.repository;


import com.example.munyaka.tables.DrugDispensing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DrugDispensingRepository extends JpaRepository<DrugDispensing, Long> {
    @Query("SELECT d.drug.drugName, d.drug.genericName, d.drug.category, " +
            "SUM(d.quantity), SUM(d.totalAmount) " +
            "FROM DrugDispensing d WHERE d.dispensingDate BETWEEN :startDate AND :endDate " +
            "GROUP BY d.drug.drugName, d.drug.genericName, d.drug.category " +
            "ORDER BY SUM(d.quantity) DESC")
    List<Object[]> getTopMedications(@Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate,
                                     @Param("limit") int limit);

    @Query("SELECT d.drug.drugName, d.drug.category, SUM(d.quantity) " +
            "FROM DrugDispensing d WHERE d.dispensingDate >= :date " +
            "GROUP BY d.drug.drugName, d.drug.category " +
            "ORDER BY SUM(d.quantity) DESC LIMIT :limit")
    List<Object[]> getFastMovingItems(@Param("date") LocalDate date, @Param("limit") int limit);

    @Query("SELECT d.drug.drugName, d.drug.category, MAX(d.dispensingDate) as lastSale " +
            "FROM DrugDispensing d GROUP BY d.drug.drugName, d.drug.category " +
            "HAVING MAX(d.dispensingDate) < :date ORDER BY lastSale ASC LIMIT :limit")
    List<Object[]> getSlowMovingItems(@Param("date") LocalDate date, @Param("limit") int limit);
    List<DrugDispensing> findByDrugId(Long drugId);
    List<DrugDispensing> findByPatientNameContainingIgnoreCase(String patientName);
    List<DrugDispensing> findByPrescriptionNumber(String prescriptionNumber);
    List<DrugDispensing> findByDispensingDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("SELECT dd FROM DrugDispensing dd WHERE dd.drug.id = :drugId")
    Page<DrugDispensing> findByDrugId(@Param("drugId") Long drugId, Pageable pageable);

    @Query("SELECT SUM(dd.quantity) FROM DrugDispensing dd WHERE dd.drug.id = :drugId AND dd.dispensingDate BETWEEN :startDate AND :endDate")
    Long getTotalDispensedQuantity(
            @Param("drugId") Long drugId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT SUM(dd.totalAmount) FROM DrugDispensing dd WHERE dd.dispensingDate BETWEEN :startDate AND :endDate")
    Double getTotalSales(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT dd.drug.category, SUM(dd.quantity) FROM DrugDispensing dd " +
            "WHERE dd.dispensingDate BETWEEN :startDate AND :endDate " +
            "GROUP BY dd.drug.category")
    List<Object[]> getSalesByCategory(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}