package com.example.munyaka.services;

import com.example.munyaka.DTO.*;
import com.example.munyaka.repository.*;
import com.example.munyaka.tables.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PharmacyDashboardService {

    private final DrugRepository drugRepository;
    private final PharmacySaleRepository pharmacySaleRepository;
    private final SupplierRepository supplierRepository;

    public PharmacyDashboardDTO getDashboardData(String range) {
        log.info("Getting pharmacy dashboard data for range: {}", range);

        LocalDate today = LocalDate.now();
        LocalDate startDate, endDate;

        // Determine date range based on parameter
        switch (range.toLowerCase()) {
            case "today":
                startDate = today;
                endDate = today;
                break;
            case "week":
                startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                endDate = today;
                break;
            case "month":
            default:
                startDate = today.withDayOfMonth(1);
                endDate = today;
                break;
        }

        return PharmacyDashboardDTO.builder()
                .pharmacyStats(getPharmacyStats(range))
                .recentActivities(getRecentActivities())
                .topMedications(getTopMedications(startDate, endDate))
                .categoryDistribution(getCategoryDistribution())
                .quickStats(getQuickStats())
                .build();
    }

    private PharmacyDashboardDTO.PharmacyStats getPharmacyStats(String range) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.withDayOfMonth(1);
        LocalDate endDate = today;
        LocalDate lastMonthStart = startDate.minusMonths(1).withDayOfMonth(1);
        LocalDate lastMonthEnd = startDate.minusDays(1);

        // Calculate revenue metrics
        BigDecimal totalRevenue = pharmacySaleRepository.getTotalRevenue();
        BigDecimal todayRevenue = pharmacySaleRepository.getRevenueBetween(today, today);
        BigDecimal monthlyRevenue = pharmacySaleRepository.getRevenueBetween(startDate, endDate);
        BigDecimal weeklyRevenue = pharmacySaleRepository.getRevenueBetween(
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                today
        );
        BigDecimal lastMonthRevenue = pharmacySaleRepository.getRevenueBetween(lastMonthStart, lastMonthEnd);

        // Calculate revenue change percentage
        Double revenueChange = calculatePercentageChange(lastMonthRevenue, monthlyRevenue);

        // Customer metrics
        Integer totalCustomers = pharmacySaleRepository.countDistinctCustomers();
        Integer todayCustomers = pharmacySaleRepository.countCustomersBetween(today, today);

        // Inventory metrics
        BigDecimal inventoryValue = drugRepository.calculateTotalInventoryValue();
        Integer lowStockItems = drugRepository.countLowStockItems();
        Integer nearExpiryItems = drugRepository.countNearExpiryItems(LocalDate.ofEpochDay(90));
        Integer expiredItems = drugRepository.countExpiredItems();
        Integer totalProducts = drugRepository.countActiveDrugs();

        // Monthly breakdown
        List<PharmacyDashboardDTO.MonthlyBreakdown> monthlyBreakdown = getMonthlyBreakdown(startDate, endDate);

        return PharmacyDashboardDTO.PharmacyStats.builder()
                .totalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO)
                .todayRevenue(todayRevenue != null ? todayRevenue : BigDecimal.ZERO)
                .monthlyRevenue(monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO)
                .weeklyRevenue(weeklyRevenue != null ? weeklyRevenue : BigDecimal.ZERO)
                .revenueChange(revenueChange)
                .inventoryValue(inventoryValue != null ? inventoryValue : BigDecimal.ZERO)
                .lowStockItems(lowStockItems)
                .nearExpiryItems(nearExpiryItems)
                .expiredItems(expiredItems)
                .totalProducts(totalProducts)
                .totalCustomers(totalCustomers)
                .todayCustomers(todayCustomers)
                .monthlyBreakdown(monthlyBreakdown)
                .build();
    }

    private List<PharmacyDashboardDTO.MonthlyBreakdown> getMonthlyBreakdown(LocalDate startDate, LocalDate endDate) {
        List<Object[]> salesData = pharmacySaleRepository.getDailySalesBreakdown(startDate, endDate);

        Map<String, PharmacyDashboardDTO.MonthlyBreakdown> breakdownMap = new LinkedHashMap<>();

        // Initialize all dates in range
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            String dateKey = current.toString();
            breakdownMap.put(dateKey, PharmacyDashboardDTO.MonthlyBreakdown.builder()
                    .date(dateKey)
                    .sales(BigDecimal.ZERO)
                    .transactions(0)
                    .customers(0)
                    .build());
            current = current.plusDays(1);
        }

        // Fill sales data
        for (Object[] data : salesData) {
            String date = ((LocalDate) data[0]).toString();
            BigDecimal sales = (BigDecimal) data[1];
            Integer transactions = ((Long) data[2]).intValue();
            Integer customers = ((Long) data[3]).intValue();

            if (breakdownMap.containsKey(date)) {
                PharmacyDashboardDTO.MonthlyBreakdown mb = breakdownMap.get(date);
                mb.setSales(sales);
                mb.setTransactions(transactions);
                mb.setCustomers(customers);
            }
        }

        return new ArrayList<>(breakdownMap.values());
    }

    private List<PharmacyDashboardDTO.PharmacyActivity> getRecentActivities() {
        List<PharmacyDashboardDTO.PharmacyActivity> activities = new ArrayList<>();

        // Date-only formatter (fix for the error)
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        // Recent sales
        List<PharmacySale> recentSales = pharmacySaleRepository.findRecentSales(Pageable.ofSize(10));
        for (PharmacySale sale : recentSales) {
            activities.add(PharmacyDashboardDTO.PharmacyActivity.builder()
                    .type("sale")
                    .message("Sale completed")
                    .details(String.format("Customer: %s | Items: %d | Amount: KSh %s",
                            sale.getCustomerName(),
                            sale.getItems().size(),
                            sale.getGrandTotal()))
                    .amount(sale.getGrandTotal())
                    .time(sale.getSaleDate().format(dateFormatter))  // Fixed: using date-only formatter
                    .status("completed")
                    .timestamp(sale.getSaleDate().atStartOfDay())
                    .build());
        }

        // Current date for alerts
        String currentDate = LocalDate.now().format(dateFormatter);
        LocalDateTime now = LocalDateTime.now();

        // Low stock alerts
        List<Drug> lowStockDrugs = drugRepository.findLowStockDrugs();
        for (Drug drug : lowStockDrugs) {
            activities.add(PharmacyDashboardDTO.PharmacyActivity.builder()
                    .type("alert")
                    .message("Low stock alert")
                    .details(String.format("%s - Only %d units left (Reorder: %d)",
                            drug.getDrugName(),
                            drug.getStockQuantity(),
                            drug.getReorderLevel()))
                    .time(currentDate)
                    .status("warning")
                    .timestamp(now)
                    .build());
        }

        // Near expiry alerts
        List<Drug> nearExpiryDrugs = drugRepository.findNearExpiryDrugs(LocalDate.ofEpochDay(30));
        for (Drug drug : nearExpiryDrugs) {
            activities.add(PharmacyDashboardDTO.PharmacyActivity.builder()
                    .type("expiry")
                    .message("Near expiry alert")
                    .details(String.format("%s expires on %s",
                            drug.getDrugName(),
                            drug.getExpiryDate().format(dateFormatter)))
                    .time(currentDate)
                    .status("warning")
                    .timestamp(now)
                    .build());
        }

        // Expired drugs alerts
        List<Drug> expiredDrugs = drugRepository.findExpiredDrugs();
        for (Drug drug : expiredDrugs) {
            activities.add(PharmacyDashboardDTO.PharmacyActivity.builder()
                    .type("expiry")
                    .message("Drug expired")
                    .details(String.format("%s expired on %s",
                            drug.getDrugName(),
                            drug.getExpiryDate().format(dateFormatter)))
                    .time(currentDate)
                    .status("warning")
                    .timestamp(now)
                    .build());
        }

        // Sort by timestamp descending
        activities.sort((a1, a2) -> a2.getTimestamp().compareTo(a1.getTimestamp()));

        return activities.stream().limit(15).collect(Collectors.toList());
    }

    private List<PharmacyDashboardDTO.TopMedication> getTopMedications(LocalDate startDate, LocalDate endDate) {
        List<Object[]> topMedicationsData = pharmacySaleRepository.getTopMedications(startDate, endDate, 10);

        return topMedicationsData.stream()
                .map(data -> {
                    String drugName = (String) data[0];
                    String genericName = (String) data[1];
                    String category = (String) data[2];
                    Long totalSold = (Long) data[3];
                    BigDecimal totalRevenue = (BigDecimal) data[4];
                    BigDecimal averagePrice = totalSold > 0 ?
                            totalRevenue.divide(BigDecimal.valueOf(totalSold), 2, RoundingMode.HALF_UP) :
                            BigDecimal.ZERO;

                    return PharmacyDashboardDTO.TopMedication.builder()
                            .drugName(drugName)
                            .genericName(genericName != null ? genericName : "N/A")
                            .category(category != null ? category : "Other")
                            .totalSold(totalSold.intValue())
                            .totalRevenue(totalRevenue)
                            .averagePrice(averagePrice)
                            .build();
                })
                .collect(Collectors.toList());
    }

    private List<PharmacyDashboardDTO.CategoryDistribution> getCategoryDistribution() {
        List<Object[]> categoryData = drugRepository.getCategoryDistribution();
        Long totalCount = categoryData.stream()
                .mapToLong(data -> (Long) data[1])
                .sum();
        BigDecimal totalValue = categoryData.stream()
                .map(data -> (BigDecimal) data[2])
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return categoryData.stream()
                .map(data -> {
                    String category = (String) data[0];
                    Long count = (Long) data[1];
                    BigDecimal value = (BigDecimal) data[2];
                    Double percentage = totalCount > 0 ?
                            (count.doubleValue() / totalCount.doubleValue()) * 100 : 0;

                    return PharmacyDashboardDTO.CategoryDistribution.builder()
                            .category(category)
                            .count(count)
                            .value(value)
                            .percentage(Math.round(percentage * 100.0) / 100.0)
                            .build();
                })
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());
    }

    private PharmacyDashboardDTO.QuickStats getQuickStats() {
        LocalDate today = LocalDate.now();

        Integer todayTransactions = pharmacySaleRepository.countSalesBetween(today, today);
        Integer todayCustomers = pharmacySaleRepository.countCustomersBetween(today, today);
        Integer outOfStockItems = drugRepository.countOutOfStockItems();


        BigDecimal todayRevenue = pharmacySaleRepository.getRevenueBetween(today, today);
        BigDecimal averageTransactionValue = todayTransactions > 0 ?
                todayRevenue.divide(BigDecimal.valueOf(todayTransactions), 2, RoundingMode.HALF_UP) :
                BigDecimal.ZERO;

        // Get highest sale today
        BigDecimal highestSale = pharmacySaleRepository.getHighestSale(today, today);

        // Calculate prescription vs OTC revenue
        BigDecimal prescriptionRevenue = pharmacySaleRepository.getPrescriptionRevenue(today, today);
        BigDecimal otcRevenue = todayRevenue.subtract(prescriptionRevenue != null ? prescriptionRevenue : BigDecimal.ZERO);

        return PharmacyDashboardDTO.QuickStats.builder()
                .todayTransactions(todayTransactions)
                .todayCustomers(todayCustomers)
                .averageTransactionValue(averageTransactionValue)
                .highestSale(highestSale != null ? highestSale : BigDecimal.ZERO)
                .outOfStockItems(outOfStockItems)

                .prescriptionRevenue(prescriptionRevenue)
                .otcRevenue(otcRevenue)
                .build();
    }

    public Map<String, Object> getPharmacyStats() {
        LocalDate today = LocalDate.now();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        LocalDate startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        Map<String, Object> stats = new HashMap<>();

        // Revenue stats
        BigDecimal totalRevenue = pharmacySaleRepository.getTotalRevenue();
        BigDecimal monthlyRevenue = pharmacySaleRepository.getRevenueBetween(startOfMonth, today);
        BigDecimal weeklyRevenue = pharmacySaleRepository.getRevenueBetween(startOfWeek, today);
        BigDecimal todayRevenue = pharmacySaleRepository.getRevenueBetween(today, today);

        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("monthlyRevenue", monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO);
        stats.put("weeklyRevenue", weeklyRevenue != null ? weeklyRevenue : BigDecimal.ZERO);
        stats.put("todayRevenue", todayRevenue != null ? todayRevenue : BigDecimal.ZERO);

        // Inventory stats
        BigDecimal inventoryValue = drugRepository.calculateTotalInventoryValue();
        Integer totalProducts = drugRepository.countActiveDrugs();
        Integer lowStockItems = drugRepository.countLowStockItems();
        Integer nearExpiryItems = drugRepository.countNearExpiryItems(LocalDate.ofEpochDay(30));
        Integer expiredItems = drugRepository.countExpiredItems();

        stats.put("inventoryValue", inventoryValue != null ? inventoryValue : BigDecimal.ZERO);
        stats.put("totalProducts", totalProducts);
        stats.put("lowStockItems", lowStockItems);
        stats.put("nearExpiryItems", nearExpiryItems);
        stats.put("expiredItems", expiredItems);

        // Customer stats
        Integer totalCustomers = pharmacySaleRepository.countDistinctCustomers();
        Integer todayCustomers = pharmacySaleRepository.countCustomersBetween(today, today);
        Integer monthlyCustomers = pharmacySaleRepository.countCustomersBetween(startOfMonth, today);

        stats.put("totalCustomers", totalCustomers);
        stats.put("todayCustomers", todayCustomers);
        stats.put("monthlyCustomers", monthlyCustomers);

        // Transaction stats
        Integer totalTransactions = pharmacySaleRepository.countAllSales();
        Integer todayTransactions = pharmacySaleRepository.countSalesBetween(today, today);
        Integer monthlyTransactions = pharmacySaleRepository.countSalesBetween(startOfMonth, today);

        stats.put("totalTransactions", totalTransactions);
        stats.put("todayTransactions", todayTransactions);
        stats.put("monthlyTransactions", monthlyTransactions);

        // Supplier stats

        return stats;
    }

    public Map<String, Object> getRevenueAnalytics(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> analytics = new HashMap<>();

        // Daily revenue breakdown
        List<Object[]> dailyRevenue = pharmacySaleRepository.getDailyRevenue(startDate, endDate);
        List<Map<String, Object>> revenueChart = new ArrayList<>();

        for (Object[] data : dailyRevenue) {
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", ((LocalDate) data[0]).toString());
            dayData.put("revenue", data[1]);
            dayData.put("transactions", data[2]);
            dayData.put("customers", data[3]);
            revenueChart.add(dayData);
        }

        analytics.put("dailyRevenue", revenueChart);

        // Revenue by payment method
        List<Object[]> revenueByPayment = pharmacySaleRepository.getRevenueByPaymentMethod(startDate, endDate);
        analytics.put("revenueByPayment", revenueByPayment);

        // Top revenue categories
        List<Object[]> revenueByCategory = pharmacySaleRepository.getRevenueByCategory(startDate, endDate);
        analytics.put("revenueByCategory", revenueByCategory);

        // Average transaction value
        BigDecimal totalRevenue = pharmacySaleRepository.getRevenueBetween(startDate, endDate);
        Integer transactionCount = pharmacySaleRepository.countSalesBetween(startDate, endDate);
        BigDecimal avgTransaction = transactionCount > 0 ?
                totalRevenue.divide(BigDecimal.valueOf(transactionCount), 2, RoundingMode.HALF_UP) :
                BigDecimal.ZERO;

        analytics.put("avgTransactionValue", avgTransaction);
        analytics.put("totalTransactions", transactionCount);
        analytics.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);

        return analytics;
    }

    public Map<String, Object> getInventoryOverview() {
        Map<String, Object> overview = new HashMap<>();

        // Stock status summary
        overview.put("inStock", drugRepository.countInStockItems());
        overview.put("lowStock", drugRepository.countLowStockItems());
        overview.put("outOfStock", drugRepository.countOutOfStockItems());

        // Expiry status
        overview.put("expired", drugRepository.countExpiredItems());
        overview.put("nearExpiry", drugRepository.countNearExpiryItems(LocalDate.ofEpochDay(30)));
        overview.put("safe", drugRepository.countSafeItems());

        // Value by category
        List<Object[]> valueByCategory = drugRepository.getValueByCategory();
        overview.put("valueByCategory", valueByCategory);

        // Top valuable items
        List<Drug> topValuableItems = drugRepository.findTopValuableItems(10);
        overview.put("topValuableItems", topValuableItems.stream()
                .map(drug -> Map.of(
                        "name", drug.getDrugName(),
                        "category", drug.getCategory(),
                        "stock", drug.getStockQuantity(),
                        "unitCost", drug.getCostPrice(),
                        "totalValue", drug.getCostPrice().multiply(BigDecimal.valueOf(drug.getStockQuantity()))
                ))
                .collect(Collectors.toList()));

        // Total inventory value
        BigDecimal totalValue = drugRepository.calculateTotalInventoryValue();
        overview.put("totalInventoryValue", totalValue != null ? totalValue : BigDecimal.ZERO);

        return overview;
    }

    public Map<String, Object> getPharmacyAlerts() {
        Map<String, Object> alerts = new HashMap<>();

        // Stock alerts
        List<Drug> lowStockDrugs = drugRepository.findLowStockDrugs();
        alerts.put("lowStock", lowStockDrugs.stream()
                .map(drug -> Map.of(
                        "id", drug.getId(),
                        "name", drug.getDrugName(),
                        "currentStock", drug.getStockQuantity(),
                        "reorderLevel", drug.getReorderLevel(),
                        "criticalLevel", drug.getCriticalLevel()
                ))
                .collect(Collectors.toList()));

        // Expiry alerts
        List<Drug> nearExpiryDrugs = drugRepository.findNearExpiryDrugs(LocalDate.ofEpochDay(30));
        alerts.put("nearExpiry", nearExpiryDrugs.stream()
                .map(drug -> Map.of(
                        "id", drug.getId(),
                        "name", drug.getDrugName(),
                        "expiryDate", drug.getExpiryDate(),
                        "daysUntilExpiry", java.time.temporal.ChronoUnit.DAYS.between(
                                LocalDate.now(), drug.getExpiryDate()
                        ),
                        "batchNumber", drug.getBatchNumber()
                ))
                .collect(Collectors.toList()));

        // Expired drugs
        List<Drug> expiredDrugs = drugRepository.findExpiredDrugs();
        alerts.put("expired", expiredDrugs.stream()
                .map(drug -> Map.of(
                        "id", drug.getId(),
                        "name", drug.getDrugName(),
                        "expiryDate", drug.getExpiryDate(),
                        "batchNumber", drug.getBatchNumber(),
                        "stockQuantity", drug.getStockQuantity()
                ))
                .collect(Collectors.toList()));

        return alerts;
    }

    private Double calculatePercentageChange(BigDecimal oldValue, BigDecimal newValue) {
        if (oldValue == null || oldValue.compareTo(BigDecimal.ZERO) == 0) {
            return newValue != null && newValue.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0;
        }

        BigDecimal change = newValue.subtract(oldValue);
        return change.divide(oldValue, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }
}