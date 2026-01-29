package com.example.munyaka.services;

import com.example.munyaka.DTO.DrugRequestDTO;
import com.example.munyaka.DTO.DrugResponseDTO;
import com.example.munyaka.DTO.DrugSearchRequest;
import com.example.munyaka.repository.DrugDispensingRepository;
import com.example.munyaka.repository.DrugRepository;
import com.example.munyaka.tables.Drug;
import com.example.munyaka.tables.DrugDispensing;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DrugServiceImpl implements DrugService {
    @Autowired
    private final DrugRepository drugRepository;
    @Autowired
    private final DrugDispensingRepository dispensingRepository;
    @Autowired
    private final ObjectMapper objectMapper;

    @Override
    public DrugResponseDTO createDrug(DrugRequestDTO drugRequestDTO) {
        log.info("Creating new drug: {}", drugRequestDTO.getDrugName());

        // Check if drug with same name and batch already exists
        Optional<Drug> existingDrug = drugRepository.findByDrugNameAndBatchNumber(
                drugRequestDTO.getDrugName(),
                drugRequestDTO.getBatchNumber()
        );

        if (existingDrug.isPresent()) {
            throw new IllegalArgumentException("Drug with same name and batch already exists");
        }

        Drug drug = drugRequestDTO.toEntity();
        drug = drugRepository.save(drug);

        log.info("Drug created successfully with ID: {}", drug.getId());
        return DrugResponseDTO.fromEntity(drug);
    }

    @Override
    public DrugResponseDTO getDrugById(Long id) {
        log.info("Fetching drug with ID: {}", id);

        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        return DrugResponseDTO.fromEntity(drug);
    }

    @Override
    public Page<DrugResponseDTO> getAllDrugs(Pageable pageable) {
        log.info("Fetching all drugs with pagination: {}", pageable);

        return drugRepository.findAll(pageable)
                .map(DrugResponseDTO::fromEntity);
    }

    @Override
    public DrugResponseDTO updateDrug(Long id, DrugRequestDTO drugRequestDTO) {
        log.info("Updating drug with ID: {}", id);

        Drug existingDrug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        // Update fields
        existingDrug.setDrugName(drugRequestDTO.getDrugName());
        existingDrug.setBrandName(drugRequestDTO.getBrandName());
        existingDrug.setGenericName(drugRequestDTO.getGenericName());
        existingDrug.setCategory(drugRequestDTO.getCategory());
        existingDrug.setDrugType(drugRequestDTO.getDrugType());
        existingDrug.setDosageForm(drugRequestDTO.getDosageForm());
        existingDrug.setStrength(drugRequestDTO.getStrength());
        existingDrug.setStrengthUnit(drugRequestDTO.getStrengthUnit());
        existingDrug.setPackageSize(drugRequestDTO.getPackageSize());
        existingDrug.setPackageUnit(drugRequestDTO.getPackageUnit());
        existingDrug.setDescription(drugRequestDTO.getDescription());
        existingDrug.setTherapeuticClass(drugRequestDTO.getTherapeuticClass());
        existingDrug.setManufacturer(drugRequestDTO.getManufacturer());
        existingDrug.setSupplier(drugRequestDTO.getSupplier());
        existingDrug.setCostPrice(drugRequestDTO.getCostPrice());
        existingDrug.setSellingPrice(drugRequestDTO.getSellingPrice());
        existingDrug.setWholesalePrice(drugRequestDTO.getWholesalePrice());
        existingDrug.setInsuranceCovered(drugRequestDTO.getInsuranceCovered());
        existingDrug.setNhifCode(drugRequestDTO.getNhifCode());
        existingDrug.setBatchNumber(drugRequestDTO.getBatchNumber());
        existingDrug.setExpiryDate(drugRequestDTO.getExpiryDate());
        existingDrug.setManufacturingDate(drugRequestDTO.getManufacturingDate());
        existingDrug.setStockQuantity(drugRequestDTO.getStockQuantity());
        existingDrug.setReorderLevel(drugRequestDTO.getReorderLevel());
        existingDrug.setCriticalLevel(drugRequestDTO.getCriticalLevel());
        existingDrug.setLocationInPharmacy(drugRequestDTO.getLocationInPharmacy());
        existingDrug.setAdultDosage(drugRequestDTO.getAdultDosage());
        existingDrug.setPediatricDosage(drugRequestDTO.getPediatricDosage());
        existingDrug.setGeriatricDosage(drugRequestDTO.getGeriatricDosage());
        existingDrug.setRenalDoseAdjustment(drugRequestDTO.getRenalDoseAdjustment());
        existingDrug.setHepaticDoseAdjustment(drugRequestDTO.getHepaticDoseAdjustment());
        existingDrug.setAdministrationRoute(drugRequestDTO.getAdministrationRoute());
        existingDrug.setAdministrationInstructions(drugRequestDTO.getAdministrationInstructions());
        existingDrug.setFrequency(drugRequestDTO.getFrequency());
        existingDrug.setDuration(drugRequestDTO.getDuration());
        existingDrug.setMaxDailyDose(drugRequestDTO.getMaxDailyDose());
        existingDrug.setStorageConditions(drugRequestDTO.getStorageConditions());
        existingDrug.setShelfLife(drugRequestDTO.getShelfLife());
        existingDrug.setShelfLifeUnit(drugRequestDTO.getShelfLifeUnit());
        existingDrug.setPrescriptionRequired(drugRequestDTO.getPrescriptionRequired());
        existingDrug.setSchedule(drugRequestDTO.getSchedule());
        existingDrug.setRegulatoryStatus(drugRequestDTO.getRegulatoryStatus());
        existingDrug.setNdaNumber(drugRequestDTO.getNdaNumber());
        existingDrug.setPcpbNumber(drugRequestDTO.getPcpbNumber());
        existingDrug.setBarcode(drugRequestDTO.getBarcode());
        existingDrug.setNdcCode(drugRequestDTO.getNdcCode());
        existingDrug.setAtcCode(drugRequestDTO.getAtcCode());
        existingDrug.setIsActive(drugRequestDTO.getIsActive());

        // Update JSON fields
        existingDrug.setIndications(convertListToJson(drugRequestDTO.getIndications()));
        existingDrug.setContraindications(convertListToJson(drugRequestDTO.getContraindications()));
        existingDrug.setSideEffects(convertListToJson(drugRequestDTO.getSideEffects()));
        existingDrug.setPrecautions(convertListToJson(drugRequestDTO.getPrecautions()));
        existingDrug.setDrugInteractions(convertListToJson(drugRequestDTO.getDrugInteractions()));

        // Update statuses
        existingDrug.updateExpiryStatus();
        existingDrug.updateStockStatus();

        Drug updatedDrug = drugRepository.save(existingDrug);
        log.info("Drug updated successfully with ID: {}", id);

        return DrugResponseDTO.fromEntity(updatedDrug);
    }

    @Override
    public void deleteDrug(Long id) {
        log.info("Deleting drug with ID: {}", id);

        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        // Check if drug has dispensing records
        List<DrugDispensing> dispensingRecords = dispensingRepository.findByDrugId(id);
        if (!dispensingRecords.isEmpty()) {
            throw new IllegalStateException("Cannot delete drug with existing dispensing records");
        }

        drugRepository.delete(drug);
        log.info("Drug deleted successfully with ID: {}", id);
    }

    @Override
    public Page<DrugResponseDTO> searchDrugs(String keyword, Pageable pageable) {
        log.info("Searching drugs with keyword: {}", keyword);

        return drugRepository.searchDrugs(keyword, pageable)
                .map(DrugResponseDTO::fromEntity);
    }

    @Override
    public Page<DrugResponseDTO> filterDrugs(DrugSearchRequest searchRequest, Pageable pageable) {
        log.info("Filtering drugs with request: {}", searchRequest);

        // This is a simplified implementation. In production, you would use
        // Specification or QueryDSL for complex filtering
        return (Page<DrugResponseDTO>) drugRepository.findAll(pageable)
                .map(DrugResponseDTO::fromEntity)
                .filter(drug -> matchesFilter(drug, searchRequest));
    }

    private boolean matchesFilter(DrugResponseDTO drug, DrugSearchRequest filter) {
        if (filter.getKeyword() != null && !filter.getKeyword().isEmpty()) {
            String keyword = filter.getKeyword().toLowerCase();
            if (!drug.getDrugName().toLowerCase().contains(keyword) &&
                    !drug.getGenericName().toLowerCase().contains(keyword) &&
                    !drug.getBrandName().toLowerCase().contains(keyword)) {
                return false;
            }
        }

        if (filter.getCategory() != null && !filter.getCategory().isEmpty()) {
            if (!drug.getCategory().equals(filter.getCategory())) {
                return false;
            }
        }

        if (filter.getManufacturer() != null && !filter.getManufacturer().isEmpty()) {
            if (!drug.getManufacturer().equals(filter.getManufacturer())) {
                return false;
            }
        }

        if (filter.getExpiryStatus() != null && !filter.getExpiryStatus().isEmpty()) {
            if (!drug.getExpiryStatus().equals(filter.getExpiryStatus())) {
                return false;
            }
        }

        if (filter.getStockStatus() != null && !filter.getStockStatus().isEmpty()) {
            if (!drug.getStockStatus().equals(filter.getStockStatus())) {
                return false;
            }
        }

        if (filter.getInsuranceCovered() != null) {
            if (!drug.getInsuranceCovered().equals(filter.getInsuranceCovered())) {
                return false;
            }
        }

        if (filter.getPrescriptionRequired() != null) {
            if (!drug.getPrescriptionRequired().equals(filter.getPrescriptionRequired())) {
                return false;
            }
        }

        if (filter.getMinStock() != null) {
            if (drug.getStockQuantity() < filter.getMinStock()) {
                return false;
            }
        }

        if (filter.getMaxStock() != null) {
            if (drug.getStockQuantity() > filter.getMaxStock()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public DrugResponseDTO restockDrug(Long id, Integer quantity, String batchNumber, LocalDate expiryDate) {
        log.info("Restocking drug ID: {} with quantity: {}", id, quantity);

        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        // Update stock
        drug.setStockQuantity(drug.getStockQuantity() + quantity);

        // Update batch and expiry if provided
        if (batchNumber != null && !batchNumber.isEmpty()) {
            drug.setBatchNumber(batchNumber);
        }

        if (expiryDate != null) {
            drug.setExpiryDate(expiryDate);
        }

        // Update statuses
        drug.updateStockStatus();
        drug.updateExpiryStatus();

        Drug updatedDrug = drugRepository.save(drug);
        log.info("Drug restocked successfully. New stock: {}", updatedDrug.getStockQuantity());

        return DrugResponseDTO.fromEntity(updatedDrug);
    }

    @Override
    public DrugResponseDTO dispenseDrug(Long id, Integer quantity, String patientName, String prescriptionNumber) {
        log.info("Dispensing drug ID: {} with quantity: {} to patient: {}", id, quantity, patientName);

        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        if (drug.getStockQuantity() < quantity) {
            throw new IllegalStateException("Insufficient stock. Available: " + drug.getStockQuantity());
        }

        // Update stock
        drug.setStockQuantity(drug.getStockQuantity() - quantity);
        drug.updateStockStatus();

        // Create dispensing record
        DrugDispensing dispensing = DrugDispensing.builder()
                .drug(drug)
                .quantity(quantity)
                .patientName(patientName)
                .prescriptionNumber(prescriptionNumber)
                .dispensedBy("System") // In production, get from authentication
                .sellingPrice(drug.getSellingPrice())
                .totalAmount(drug.getSellingPrice().multiply(BigDecimal.valueOf(quantity)))
                .dispensingDate(LocalDate.now())
                .build();

        dispensingRepository.save(dispensing);
        Drug updatedDrug = drugRepository.save(drug);

        log.info("Drug dispensed successfully. Remaining stock: {}", updatedDrug.getStockQuantity());
        return DrugResponseDTO.fromEntity(updatedDrug);
    }

    @Override
    public DrugResponseDTO updateStock(Long id, Integer newQuantity) {
        log.info("Updating stock for drug ID: {} to quantity: {}", id, newQuantity);

        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));

        if (newQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative");
        }

        drug.setStockQuantity(newQuantity);
        drug.updateStockStatus();

        Drug updatedDrug = drugRepository.save(drug);
        log.info("Stock updated successfully for drug ID: {}", id);

        return DrugResponseDTO.fromEntity(updatedDrug);
    }

    @Override
    public void updateDrugStatuses() {
        log.info("Updating drug statuses");

        List<Drug> allDrugs = drugRepository.findAll();

        for (Drug drug : allDrugs) {
            drug.updateExpiryStatus();
            drug.updateStockStatus();
        }

        drugRepository.saveAll(allDrugs);
        log.info("Drug statuses updated successfully");
    }

    @Override
    public List<DrugResponseDTO> getNearExpiryDrugs(Integer days) {
        log.info("Fetching drugs expiring within {} days", days);

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(days != null ? days : 90);

        return drugRepository.findDrugsExpiringBetween(startDate, endDate).stream()
                .map(DrugResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<DrugResponseDTO> getLowStockDrugs() {
        log.info("Fetching low stock drugs");

        return drugRepository.findDrugsBelowCriticalLevel().stream()
                .map(DrugResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<DrugResponseDTO> getExpiredDrugs() {
        log.info("Fetching expired drugs");

        return drugRepository.findExpiredDrugs(LocalDate.now()).stream()
                .map(DrugResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }
    @Override
    public Page<DrugResponseDTO> searchDrugsByCategory(String category, String keyword, Pageable pageable) {
        log.info("Searching drugs by category: '{}'", category);

        // Get all drugs and filter by category
        Page<Drug> allDrugs = drugRepository.findAll(pageable);

        // Filter by category and isActive
        List<Drug> filteredDrugs = allDrugs.getContent().stream()
                .filter(drug -> category.equalsIgnoreCase(drug.getCategory()))
                .filter(drug -> drug.getIsActive() != null && drug.getIsActive())
                .collect(Collectors.toList());

        // Create new page with filtered results
        Page<Drug> filteredPage = new PageImpl<>(
                filteredDrugs,
                pageable,
                filteredDrugs.size()
        );

        return filteredPage.map(DrugResponseDTO::fromEntity);
    }
    @Override
    public Map<String, Object> getDashboardStatistics() {
        log.info("Fetching dashboard statistics");

        Map<String, Object> stats = new HashMap<>();

        stats.put("totalDrugs", drugRepository.countTotalDrugs());
        stats.put("expiredDrugs", drugRepository.countExpiredDrugs());
        stats.put("nearExpiryDrugs", drugRepository.countNearExpiryDrugs());
        stats.put("outOfStockDrugs", drugRepository.countOutOfStockDrugs());
        stats.put("lowStockDrugs", drugRepository.countLowStockDrugs());

        // Total inventory value
        BigDecimal totalInventoryValue = drugRepository.findAll().stream()
                .map(drug -> {
                    if (drug.getCostPrice() == null || drug.getStockQuantity() == null) {
                        return BigDecimal.ZERO;
                    }
                    return drug.getCostPrice()
                            .multiply(BigDecimal.valueOf(drug.getStockQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalInventoryValue", totalInventoryValue);

        // Today's sales
        LocalDate today = LocalDate.now();
        Double todaySales = dispensingRepository.getTotalSales(today, today);
        stats.put("todaySales", todaySales != null ? todaySales : 0.0);

        // This month's sales
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        LocalDate lastDayOfMonth = today.withDayOfMonth(today.lengthOfMonth());
        Double monthSales = dispensingRepository.getTotalSales(firstDayOfMonth, lastDayOfMonth);
        stats.put("monthSales", monthSales != null ? monthSales : 0.0);

        return stats;
    }

    @Override
    public Map<String, Long> getCategoryStatistics() {
        log.info("Fetching category statistics");

        return drugRepository.countDrugsByCategory().stream()
                .collect(Collectors.toMap(
                        arr -> (String) arr[0],
                        arr -> (Long) arr[1]
                ));
    }

    @Override
    public Map<String, Long> getManufacturerStatistics() {
        log.info("Fetching manufacturer statistics");

        return drugRepository.countDrugsByManufacturer().stream()
                .collect(Collectors.toMap(
                        arr -> (String) arr[0],
                        arr -> (Long) arr[1]
                ));
    }

    @Override
    public byte[] generateInventoryReport() {
        log.info("Generating inventory report");

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Inventory Report");

            // Create header row
            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "ID", "Drug Name", "Generic Name", "Category", "Manufacturer",
                    "Batch No", "Expiry Date", "Stock Qty", "Cost Price", "Selling Price",
                    "Stock Status", "Expiry Status", "Location"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(createHeaderStyle(workbook));
            }

            // Add data rows
            List<Drug> drugs = drugRepository.findAll();
            int rowNum = 1;

            for (Drug drug : drugs) {
                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(drug.getId());
                row.createCell(1).setCellValue(drug.getDrugName());
                row.createCell(2).setCellValue(drug.getGenericName());
                row.createCell(3).setCellValue(drug.getCategory());
                row.createCell(4).setCellValue(drug.getManufacturer());
                row.createCell(5).setCellValue(drug.getBatchNumber());
                row.createCell(6).setCellValue(drug.getExpiryDate().toString());
                row.createCell(7).setCellValue(drug.getStockQuantity());
                row.createCell(8).setCellValue((RichTextString) drug.getCostPrice());
                row.createCell(9).setCellValue((RichTextString) drug.getSellingPrice());
                row.createCell(10).setCellValue(drug.getStockStatus().name());
                row.createCell(11).setCellValue(drug.getExpiryStatus().name());
                row.createCell(12).setCellValue(drug.getLocationInPharmacy());
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // Write to byte array
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();

        } catch (Exception e) {
            log.error("Error generating inventory report", e);
            throw new RuntimeException("Failed to generate report", e);
        }
    }

    @Override
    public byte[] generateExpiryReport() {
        return new byte[0];
    }

    @Override
    public byte[] generateSalesReport(LocalDate startDate, LocalDate endDate) {
        return new byte[0];
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    // Similar methods for expiryReport() and salesReport()

    private String convertListToJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            log.error("Error converting list to JSON", e);
            return "[]";
        }
    }



    // Add this method to DrugRepository

}