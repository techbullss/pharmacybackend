package com.example.munyaka.services;

import com.example.munyaka.DTO.DrugRequestDTO;
import com.example.munyaka.DTO.DrugResponseDTO;
import com.example.munyaka.DTO.DrugSearchRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DrugService {

    // CRUD operations
    DrugResponseDTO createDrug(DrugRequestDTO drugRequestDTO);
    DrugResponseDTO getDrugById(Long id);
    Page<DrugResponseDTO> getAllDrugs(Pageable pageable);
    DrugResponseDTO updateDrug(Long id, DrugRequestDTO drugRequestDTO);
    void deleteDrug(Long id);

    // Search operations
    Page<DrugResponseDTO> searchDrugs(String keyword, Pageable pageable);
    Page<DrugResponseDTO> filterDrugs(DrugSearchRequest searchRequest, Pageable pageable);
     Page<DrugResponseDTO> searchDrugsByCategory(String category, String keyword, Pageable pageable);
    // Inventory management
    DrugResponseDTO restockDrug(Long id, Integer quantity, String batchNumber, LocalDate expiryDate);
    DrugResponseDTO dispenseDrug(Long id, Integer quantity, String patientName, String prescriptionNumber);
    DrugResponseDTO updateStock(Long id, Integer newQuantity);

    // Status management
    void updateDrugStatuses();
    List<DrugResponseDTO> getNearExpiryDrugs(Integer days);
    List<DrugResponseDTO> getLowStockDrugs();
    List<DrugResponseDTO> getExpiredDrugs();

    // Statistics
    Map<String, Object> getDashboardStatistics();
    Map<String, Long> getCategoryStatistics();
    Map<String, Long> getManufacturerStatistics();

    // Report generation
    byte[] generateInventoryReport();
    byte[] generateExpiryReport();
    byte[] generateSalesReport(LocalDate startDate, LocalDate endDate);
}