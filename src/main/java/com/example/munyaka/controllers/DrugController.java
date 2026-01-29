package com.example.munyaka.controllers;

import com.example.munyaka.DTO.DrugRequestDTO;
import com.example.munyaka.DTO.DrugResponseDTO;
import com.example.munyaka.DTO.DrugSearchRequest;
import com.example.munyaka.services.DrugService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pharmacy/drugs")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Drug Management", description = "APIs for managing pharmacy drugs")
@CrossOrigin(origins = "http://localhost:3000")
public class DrugController {

    private final DrugService drugService;

    @PostMapping
    @Operation(summary = "Create a new drug")
    public ResponseEntity<DrugResponseDTO> createDrug(
            @Valid @RequestBody DrugRequestDTO drugRequestDTO) {
        log.info("POST /api/pharmacy/drugs - Creating new drug");

        DrugResponseDTO response = drugService.createDrug(drugRequestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get drug by ID")
    public ResponseEntity<DrugResponseDTO> getDrugById(
            @PathVariable Long id) {
        log.info("GET /api/pharmacy/drugs/{} - Getting drug by ID", id);

        DrugResponseDTO response = drugService.getDrugById(id);
        return ResponseEntity.ok(response);
    }
    @GetMapping("/category/{category}")
    @Operation(summary = "Search drugs by category")
    public ResponseEntity<Page<DrugResponseDTO>> searchDrugsByCategory(
            @PathVariable String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "drugName") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDirection) {

        log.info("GET /api/pharmacy/drugs/category/{} - Searching drugs by category", category);

        Sort sort = sortDirection.equalsIgnoreCase("DESC")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<DrugResponseDTO> response = drugService.searchDrugsByCategory(category, keyword, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Get all drugs with pagination")
    public ResponseEntity<Page<DrugResponseDTO>> getAllDrugs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "drugName") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDirection) {
        log.info("GET /api/pharmacy/drugs - Getting all drugs (page={}, size={})", page, size);

        Sort sort = sortDirection.equalsIgnoreCase("DESC")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<DrugResponseDTO> response = drugService.getAllDrugs(pageable);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update drug by ID")
    public ResponseEntity<DrugResponseDTO> updateDrug(
            @PathVariable Long id,
            @Valid @RequestBody DrugRequestDTO drugRequestDTO) {
        log.info("PUT /api/pharmacy/drugs/{} - Updating drug", id);

        DrugResponseDTO response = drugService.updateDrug(id, drugRequestDTO);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete drug by ID")
    public ResponseEntity<Void> deleteDrug(@PathVariable Long id) {
        log.info("DELETE /api/pharmacy/drugs/{} - Deleting drug", id);

        drugService.deleteDrug(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @Operation(summary = "Search drugs by keyword")
    public ResponseEntity<Page<DrugResponseDTO>> searchDrugs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("GET /api/pharmacy/drugs/search?keyword={} - Searching drugs", keyword);

        Pageable pageable = PageRequest.of(page, size);
        Page<DrugResponseDTO> response = drugService.searchDrugs(keyword, pageable);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/filter")
    @Operation(summary = "Filter drugs with advanced criteria")
    public ResponseEntity<Page<DrugResponseDTO>> filterDrugs(
            @RequestBody DrugSearchRequest searchRequest,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("POST /api/pharmacy/drugs/filter - Filtering drugs");

        Pageable pageable = PageRequest.of(page, size);
        Page<DrugResponseDTO> response = drugService.filterDrugs(searchRequest, pageable);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/restock")
    @Operation(summary = "Restock a drug")
    public ResponseEntity<DrugResponseDTO> restockDrug(
            @PathVariable Long id,
            @RequestParam Integer quantity,
            @RequestParam(required = false) String batchNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate) {
        log.info("POST /api/pharmacy/drugs/{}/restock - Restocking drug", id);

        DrugResponseDTO response = drugService.restockDrug(id, quantity, batchNumber, expiryDate);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/dispense")
    @Operation(summary = "Dispense a drug")
    public ResponseEntity<DrugResponseDTO> dispenseDrug(
            @PathVariable Long id,
            @RequestParam Integer quantity,
            @RequestParam String patientName,
            @RequestParam(required = false) String prescriptionNumber) {
        log.info("POST /api/pharmacy/drugs/{}/dispense - Dispensing drug", id);

        DrugResponseDTO response = drugService.dispenseDrug(id, quantity, patientName, prescriptionNumber);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/stock")
    @Operation(summary = "Update drug stock quantity")
    public ResponseEntity<DrugResponseDTO> updateStock(
            @PathVariable Long id,
            @RequestParam Integer stockQuantity) {
        log.info("PUT /api/pharmacy/drugs/{}/stock - Updating stock", id);

        DrugResponseDTO response = drugService.updateStock(id, stockQuantity);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/near-expiry")
    @Operation(summary = "Get drugs near expiry")
    public ResponseEntity<List<DrugResponseDTO>> getNearExpiryDrugs(
            @RequestParam(defaultValue = "90") Integer days) {
        log.info("GET /api/pharmacy/drugs/near-expiry - Getting near expiry drugs");

        List<DrugResponseDTO> response = drugService.getNearExpiryDrugs(days);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/low-stock")
    @Operation(summary = "Get low stock drugs")
    public ResponseEntity<List<DrugResponseDTO>> getLowStockDrugs() {
        log.info("GET /api/pharmacy/drugs/low-stock - Getting low stock drugs");

        List<DrugResponseDTO> response = drugService.getLowStockDrugs();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/expired")
    @Operation(summary = "Get expired drugs")
    public ResponseEntity<List<DrugResponseDTO>> getExpiredDrugs() {
        log.info("GET /api/pharmacy/drugs/expired - Getting expired drugs");

        List<DrugResponseDTO> response = drugService.getExpiredDrugs();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/dashboard/stats")
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<Map<String, Object>> getDashboardStatistics() {
        log.info("GET /api/pharmacy/drugs/dashboard/stats - Getting dashboard statistics");

        Map<String, Object> response = drugService.getDashboardStatistics();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/categories/stats")
    @Operation(summary = "Get category statistics")
    public ResponseEntity<Map<String, Long>> getCategoryStatistics() {
        log.info("GET /api/pharmacy/drugs/categories/stats - Getting category statistics");

        Map<String, Long> response = drugService.getCategoryStatistics();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/manufacturers/stats")
    @Operation(summary = "Get manufacturer statistics")
    public ResponseEntity<Map<String, Long>> getManufacturerStatistics() {
        log.info("GET /api/pharmacy/drugs/manufacturers/stats - Getting manufacturer statistics");

        Map<String, Long> response = drugService.getManufacturerStatistics();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/reports/inventory")
    @Operation(summary = "Generate inventory report")
    public ResponseEntity<Resource> generateInventoryReport() {
        log.info("GET /api/pharmacy/drugs/reports/inventory - Generating inventory report");

        byte[] reportBytes = drugService.generateInventoryReport();
        ByteArrayResource resource = new ByteArrayResource(reportBytes);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory-report.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(reportBytes.length)
                .body(resource);
    }

    @PostMapping("/update-statuses")
    @Operation(summary = "Update all drug statuses (expiry and stock)")
    public ResponseEntity<Void> updateDrugStatuses() {
        log.info("POST /api/pharmacy/drugs/update-statuses - Updating drug statuses");

        drugService.updateDrugStatuses();
        return ResponseEntity.ok().build();
    }
}
