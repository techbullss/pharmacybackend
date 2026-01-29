package com.example.munyaka.controllers;

import com.example.munyaka.DTO.PharmacyDashboardDTO;
import com.example.munyaka.services.PharmacyDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/pharmacy/dashboard")
@CrossOrigin(origins = "http://localhost:3000")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Pharmacy Dashboard", description = "APIs for pharmacy dashboard analytics and statistics")
public class PharmacyDashboardController {

    private final PharmacyDashboardService pharmacyDashboardService;

    @GetMapping
    @Operation(summary = "Get comprehensive pharmacy dashboard data")
    public ResponseEntity<?> getDashboardData(
            @RequestParam(defaultValue = "month") String range) {

        try {
            log.info("GET /api/pharmacy/dashboard - Fetching dashboard data (range: {})", range);

            PharmacyDashboardDTO dashboardData = pharmacyDashboardService.getDashboardData(range);
            return ResponseEntity.ok(dashboardData);
        } catch (Exception e) {
            log.error("Error fetching pharmacy dashboard data: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load dashboard data",
                            "error", e.getMessage()
                    ));
        }
    }

    @GetMapping("/stats")
    @Operation(summary = "Get pharmacy statistics")
    public ResponseEntity<?> getPharmacyStats() {
        try {
            log.info("GET /api/pharmacy/dashboard/stats - Fetching pharmacy statistics");

            Map<String, Object> stats = pharmacyDashboardService.getPharmacyStats();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", stats
            ));
        } catch (Exception e) {
            log.error("Error fetching pharmacy statistics: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load pharmacy statistics"
                    ));
        }
    }

    @GetMapping("/revenue")
    @Operation(summary = "Get revenue analytics")
    public ResponseEntity<?> getRevenueAnalytics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        try {
            log.info("GET /api/pharmacy/dashboard/revenue - Fetching revenue analytics");

            Map<String, Object> revenueData = pharmacyDashboardService.getRevenueAnalytics(startDate, endDate);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", revenueData
            ));
        } catch (Exception e) {
            log.error("Error fetching revenue analytics: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load revenue analytics"
                    ));
        }
    }

    @GetMapping("/inventory")
    @Operation(summary = "Get inventory overview")
    public ResponseEntity<?> getInventoryOverview() {
        try {
            log.info("GET /api/pharmacy/dashboard/inventory - Fetching inventory overview");

            Map<String, Object> inventoryData = pharmacyDashboardService.getInventoryOverview();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", inventoryData
            ));
        } catch (Exception e) {
            log.error("Error fetching inventory overview: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load inventory overview"
                    ));
        }
    }

    @GetMapping("/alerts")
    @Operation(summary = "Get pharmacy alerts")
    public ResponseEntity<?> getPharmacyAlerts() {
        try {
            log.info("GET /api/pharmacy/dashboard/alerts - Fetching pharmacy alerts");

            Map<String, Object> alerts = pharmacyDashboardService.getPharmacyAlerts();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", alerts
            ));
        } catch (Exception e) {
            log.error("Error fetching pharmacy alerts: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load pharmacy alerts"
                    ));
        }
    }

    @GetMapping("/test")
    @Operation(summary = "Test endpoint")
    public ResponseEntity<?> testEndpoint() {
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Pharmacy Dashboard API is working!",
                "timestamp", LocalDate.now()
        ));
    }
}