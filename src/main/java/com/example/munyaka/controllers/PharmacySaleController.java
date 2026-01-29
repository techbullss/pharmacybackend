package com.example.munyaka.controllers;

import com.example.munyaka.DTO.*;
import com.example.munyaka.repository.DrugRepository;
import com.example.munyaka.repository.PharmacySaleRepository;
import com.example.munyaka.services.PharmacySaleService;
import com.example.munyaka.tables.PharmacySale;
import com.example.munyaka.tables.PharmacySaleItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pharmacy/sales")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:3000")
public class PharmacySaleController {

    private final PharmacySaleService pharmacySaleService;

    @Autowired
    private PharmacySaleRepository pharmacySaleRepository;

    @Autowired
    private DrugRepository pharmacyDrugRepository;

    @PostMapping
    public ResponseEntity<?> createSale(@RequestBody PharmacySaleRequest request) {
        try {
            // Validate prescription drugs
            if (request.getItems().stream().anyMatch(item -> item.getPrescriptionRequired())
                    && !request.getPrescriptionVerified()) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "Prescription verification required for prescription drugs"
                        ));
            }

            PharmacySaleReceiptResponse response = pharmacySaleService.createPharmacySale(request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Pharmacy sale processed successfully",
                    "sale", response
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", e.getMessage()
                    ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to process sale: " + e.getMessage()
                    ));
        }
    }

    // GET SALE BY ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getSale(@PathVariable Long id) {
        try {
            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findActiveById(id);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found or has been deleted"
                        ));
            }

            PharmacySale sale = saleOpt.get();
            return ResponseEntity.ok(convertToPharmacySaleDTO(sale));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch pharmacy sale: " + e.getMessage()
                    ));
        }
    }

    // GET ALL PHARMACY SALES WITH PAGINATION
    @GetMapping
    public ResponseEntity<?> getPharmacySalesPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "saleDate") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        try {
            Sort sort = direction.equalsIgnoreCase("asc")
                    ? Sort.by(sortBy).ascending()
                    : Sort.by(sortBy).descending();

            Pageable pageable = PageRequest.of(page, size, sort);
            Page<PharmacySale> salePage = pharmacySaleRepository.findAllActive(pageable);

            BigDecimal totalProfit = salePage.getContent()
                    .stream()
                    .map(sale -> sale.getProfit() != null ? sale.getProfit() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            List<PharmacySaleDTO> sales = salePage.getContent()
                    .stream()
                    .map(this::convertToPharmacySaleDTO)
                    .collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("sales", sales);
            response.put("currentPage", salePage.getNumber());
            response.put("totalItems", salePage.getTotalElements());
            response.put("totalPages", salePage.getTotalPages());
            response.put("totalProfit", totalProfit);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch pharmacy sales: " + e.getMessage()
                    ));
        }
    }

    // GET SALES BY PERIOD WITH FILTER
    @GetMapping("/filter")
    public ResponseEntity<?> getPharmacySalesByPeriod(
            @RequestParam String start,
            @RequestParam String end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "saleDate,desc") String sort) {

        try {
            LocalDate startDate = LocalDate.parse(start);
            LocalDate endDate = LocalDate.parse(end);

            String[] sortParams = sort.split(",");
            String sortField = sortParams[0];
            Sort.Direction direction = (sortParams.length > 1 && sortParams[1].equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

            // Fetch paginated sales
            Page<PharmacySale> salesPage = pharmacySaleRepository.findActiveBySaleDateBetween(startDate, endDate, pageable);
            List<PharmacySaleDTO> saleDTOs = salesPage.getContent()
                    .stream()
                    .map(this::convertToPharmacySaleDTO)
                    .collect(Collectors.toList());

            // Fetch all sales for summary calculations
            List<PharmacySale> allSales = pharmacySaleRepository.findAllActiveBySaleDateBetween(startDate, endDate);
            List<PharmacySaleDTO> allSaleDTOs = allSales.stream()
                    .map(this::convertToPharmacySaleDTO)
                    .collect(Collectors.toList());

            // Summary calculations
            BigDecimal totalAmount = allSaleDTOs.stream()
                    .map(PharmacySaleDTO::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal vatAmount = allSaleDTOs.stream()
                    .map(PharmacySaleDTO::getVatAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal grandTotal = allSaleDTOs.stream()
                    .map(PharmacySaleDTO::getGrandTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalProfit = allSaleDTOs.stream()
                    .map(PharmacySaleDTO::getProfit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            int totalSales = allSaleDTOs.size();
            BigDecimal avgSale = totalSales > 0 ? grandTotal.divide(BigDecimal.valueOf(totalSales), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO;

            int totalItems = allSaleDTOs.stream()
                    .mapToInt(s -> s.getItems().size())
                    .sum();

            // Previous period deviation
            long daysBetween = java.time.Duration.between(
                    startDate.atStartOfDay(),
                    endDate.atStartOfDay()
            ).toDays() + 1;

            LocalDate prevStart = startDate.minusDays(daysBetween);
            LocalDate prevEnd = startDate.minusDays(1);

            BigDecimal prevAmount = pharmacySaleRepository.findAllActiveBySaleDateBetween(prevStart, prevEnd)
                    .stream()
                    .map(s -> s.getGrandTotal() != null ? s.getGrandTotal() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal deviation = prevAmount.compareTo(BigDecimal.ZERO) == 0
                    ? new BigDecimal("100")
                    : grandTotal.subtract(prevAmount)
                    .divide(prevAmount, 4, BigDecimal.ROUND_HALF_UP)
                    .multiply(new BigDecimal("100"));

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("sales", saleDTOs);
            response.put("summary", Map.of(
                    "totalSales", totalSales,
                    "totalAmount", totalAmount,
                    "vatAmount", vatAmount,
                    "grandTotal", grandTotal,
                    "totalProfit", totalProfit,
                    "averageSale", avgSale,
                    "totalItems", totalItems,
                    "deviation", deviation
            ));
            response.put("page", salesPage.getNumber());
            response.put("size", salesPage.getSize());
            response.put("totalElements", salesPage.getTotalElements());
            response.put("totalPages", salesPage.getTotalPages());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch pharmacy sales: " + e.getMessage()
                    ));
        }
    }

    // UPDATE PHARMACY SALE
    @PutMapping("/{id}/edit")
    @Transactional
    public ResponseEntity<?> editPharmacySaleWithItems(
            @PathVariable Long id,
            @RequestBody PharmacySaleEditRequest request) {

        try {
            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findActiveById(id);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found or has been deleted"
                        ));
            }

            PharmacySale existingSale = saleOpt.get();

            // Update basic info
            if (request.getCustomerName() != null) {
                existingSale.setCustomerName(request.getCustomerName());
            }
            if (request.getCustomerPhone() != null) {
                existingSale.setCustomerPhone(request.getCustomerPhone());
            }
            if (request.getPaymentMethod() != null) {
                existingSale.setPaymentMethod(request.getPaymentMethod());
            }
            if (request.getSaleDate() != null) {
                existingSale.setSaleDate(LocalDate.parse(request.getSaleDate()));
            }
            if (request.getPrescriptionVerified() != null) {
                existingSale.setPrescriptionVerified(request.getPrescriptionVerified());
            }
            if (request.getNote() != null) {
                existingSale.setNote(request.getNote());
            }

            // Update patient info
            if (request.getPatientInfo() != null) {
                ObjectMapper objectMapper = new ObjectMapper();
                existingSale.setPatientInfo(objectMapper.writeValueAsString(request.getPatientInfo()));
            }

            // Update sale items if provided
            if (request.getItems() != null && !request.getItems().isEmpty()) {
                // Clear existing items first
                existingSale.getItems().clear();

                BigDecimal newTotal = BigDecimal.ZERO;
                BigDecimal newProfit = BigDecimal.ZERO;

                // Add new/updated items
                for (PharmacySaleItemRequest itemRequest : request.getItems()) {
                    var drug = pharmacyDrugRepository.findById(itemRequest.getProductId())
                            .orElseThrow(() -> new RuntimeException(
                                    "Drug not found: " + itemRequest.getProductId()));

                    // Check stock availability
                    int newStock = drug.getStockQuantity() - itemRequest.getQuantity();
                    if (newStock < 0) {
                        throw new RuntimeException("Insufficient stock for drug: " + drug.getDrugName());
                    }

                    PharmacySaleItem saleItem = PharmacySaleItem.builder()
                            .sale(existingSale)
                            .drug(drug)
                            .quantity(itemRequest.getQuantity())
                            .unitPrice(itemRequest.getPrice())
                            .discountAmount(itemRequest.getDiscountAmount())
                            .total(itemRequest.getTotal())
                            .batchNumber(itemRequest.getBatchNumber())
                            .expiryDate(itemRequest.getExpiryDate())
                            .prescriptionRequired(itemRequest.getPrescriptionRequired())
                            .strength(itemRequest.getStrength())
                            .dosageForm(itemRequest.getDosageForm())
                            .build();

                    // Calculate profit for this item
                    BigDecimal buyingPrice = drug.getCostPrice();
                    BigDecimal unitProfit = itemRequest.getPrice().subtract(buyingPrice);
                    BigDecimal discountPerUnit = itemRequest.getDiscountAmount()
                            .divide(BigDecimal.valueOf(itemRequest.getQuantity()), 2, BigDecimal.ROUND_HALF_UP);
                    BigDecimal profit = unitProfit.subtract(discountPerUnit)
                            .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

                    saleItem.setProfit(profit);
                    existingSale.getItems().add(saleItem);

                    // Update totals
                    newTotal = newTotal.add(itemRequest.getTotal());
                    newProfit = newProfit.add(profit);

                    // Update drug stock
                    drug.setStockQuantity(newStock);
                    pharmacyDrugRepository.save(drug);
                }

                existingSale.setTotalAmount(newTotal);

                // Recalculate VAT and grand total
                BigDecimal newVat = newTotal.multiply(new BigDecimal("0.16"))
                        .setScale(2, BigDecimal.ROUND_HALF_UP);
                BigDecimal newGrandTotal = newTotal.add(newVat);

                existingSale.setVatAmount(newVat);
                existingSale.setGrandTotal(newGrandTotal);
                existingSale.setProfit(newProfit);
            }

            // Update payment information if provided
            if (request.getPaidAmount() != null) {
                BigDecimal grandTotal = existingSale.getGrandTotal() != null ?
                        existingSale.getGrandTotal() : BigDecimal.ZERO;
                BigDecimal paidAmount = request.getPaidAmount();
                BigDecimal balance = grandTotal.subtract(paidAmount);

                existingSale.setPaidAmount(paidAmount);
                existingSale.setBalanceDue(balance);
                existingSale.setChangeAmount(balance.compareTo(BigDecimal.ZERO) < 0 ?
                        balance.abs() : BigDecimal.ZERO);

                // Update payment status based on new payment
                if (paidAmount.compareTo(BigDecimal.ZERO) == 0) {
                    existingSale.setPaymentStatus("PENDING");
                } else if (paidAmount.compareTo(grandTotal) < 0) {
                    existingSale.setPaymentStatus("PARTIAL");
                } else if (paidAmount.compareTo(grandTotal) == 0) {
                    existingSale.setPaymentStatus("PAID");
                } else {
                    existingSale.setPaymentStatus("OVERPAID");
                }
            }

            // Save the updated sale
            PharmacySale savedSale = pharmacySaleRepository.save(existingSale);

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Pharmacy sale updated successfully");
            response.put("id", savedSale.getId());
            response.put("totalAmount", savedSale.getTotalAmount());
            response.put("vatAmount", savedSale.getVatAmount());
            response.put("grandTotal", savedSale.getGrandTotal());
            response.put("profit", savedSale.getProfit());
            response.put("paidAmount", savedSale.getPaidAmount());
            response.put("balanceDue", savedSale.getBalanceDue());
            response.put("paymentStatus", savedSale.getPaymentStatus());
            response.put("itemsCount", savedSale.getItems().size());

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "message", e.getMessage()
                    ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to update pharmacy sale: " + e.getMessage()
                    ));
        }
    }

    // SOFT DELETE PHARMACY SALE
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> softDeletePharmacySale(@PathVariable Long id) {
        try {
            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findActiveById(id);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found or already deleted",
                                "id", id
                        ));
            }

            PharmacySale sale = saleOpt.get();
            sale.setIsDeleted(true);
            sale.setDeletedAt(LocalDate.now());
            pharmacySaleRepository.save(sale);

            return ResponseEntity.ok().body(Map.of(
                    "success", true,
                    "message", "Pharmacy sale soft deleted successfully",
                    "id", id,
                    "deletedAt", sale.getDeletedAt()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to delete pharmacy sale: " + e.getMessage()
                    ));
        }
    }

    // BULK SOFT DELETE
    @DeleteMapping("/bulk")
    @Transactional
    public ResponseEntity<?> softDeletePharmacySales(@RequestBody List<Long> saleIds) {
        try {
            List<PharmacySale> sales = pharmacySaleRepository.findAllById(saleIds);
            List<Long> activeSaleIds = sales.stream()
                    .filter(sale -> !sale.getIsDeleted())
                    .map(PharmacySale::getId)
                    .collect(Collectors.toList());

            if (activeSaleIds.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "No active pharmacy sales found to delete"
                        ));
            }

            // Soft delete all
            for (Long id : activeSaleIds) {
                pharmacySaleRepository.softDelete(id);
            }

            return ResponseEntity.ok().body(Map.of(
                    "success", true,
                    "message", activeSaleIds.size() + " pharmacy sales soft deleted successfully",
                    "deletedIds", activeSaleIds,
                    "skippedIds", saleIds.stream()
                            .filter(id -> !activeSaleIds.contains(id))
                            .collect(Collectors.toList())
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to delete pharmacy sales: " + e.getMessage()
                    ));
        }
    }

    // RESTORE deleted pharmacy sale
    @PostMapping("/{id}/restore")
    @Transactional
    public ResponseEntity<?> restorePharmacySale(@PathVariable Long id) {
        try {
            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findById(id);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found",
                                "id", id
                        ));
            }

            PharmacySale sale = saleOpt.get();

            if (!sale.getIsDeleted()) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale is not deleted",
                                "id", id
                        ));
            }

            sale.setIsDeleted(false);
            sale.setDeletedAt(null);
            pharmacySaleRepository.save(sale);

            return ResponseEntity.ok().body(Map.of(
                    "success", true,
                    "message", "Pharmacy sale restored successfully",
                    "id", id
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to restore pharmacy sale: " + e.getMessage()
                    ));
        }
    }

    // GET PENDING/DEBTOR SALES
    @GetMapping("/pending")
    public ResponseEntity<?> getPendingPharmacySales() {
        try {
            List<PharmacySale> pendingSales = pharmacySaleRepository.findActivePendingSales();
            List<PharmacySaleDTO> saleDTOs = pendingSales.stream()
                    .map(this::convertToPharmacySaleDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(saleDTOs);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch pending pharmacy sales: " + e.getMessage()
                    ));
        }
    }

    // RECORD PAYMENT FOR PHARMACY SALE
    @PostMapping("/payment/{id}")
    @Transactional
    public ResponseEntity<?> recordPharmacyPayment(
            @PathVariable Long id,
            @RequestBody PaymentRequest paymentRequest) {

        try {
            System.out.println("=== Payment Request Received ===");
            System.out.println("Sale ID: " + id);
            System.out.println("Payment Amount: " + paymentRequest.getPaymentAmount());

            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findActiveById(id);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found or has been deleted"
                        ));
            }

            PharmacySale sale = saleOpt.get();
            BigDecimal paymentAmount = BigDecimal.valueOf(paymentRequest.getPaymentAmount());

            if (paymentAmount == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "Payment amount is required"
                        ));
            }

            if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", "Payment amount must be greater than zero"
                        ));
            }

            // Check if payment exceeds balance due
            if (paymentAmount.compareTo(sale.getBalanceDue()) > 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "success", false,
                                "message", String.format("Payment amount (KSh %.2f) exceeds balance due (KSh %.2f)",
                                        paymentAmount, sale.getBalanceDue())
                        ));
            }

            // Update paid amount and balance due
            BigDecimal currentPaid = sale.getPaidAmount() != null ? sale.getPaidAmount() : BigDecimal.ZERO;
            BigDecimal newPaidAmount = currentPaid.add(paymentAmount);
            BigDecimal newBalanceDue = sale.getGrandTotal().subtract(newPaidAmount);

            sale.setPaidAmount(newPaidAmount);
            sale.setBalanceDue(newBalanceDue);

            // Update payment status
            if (newBalanceDue.compareTo(BigDecimal.ZERO) <= 0) {
                sale.setPaymentStatus("PAID");
                sale.setChangeAmount(newBalanceDue.abs());
            } else if (newPaidAmount.compareTo(BigDecimal.ZERO) > 0) {
                sale.setPaymentStatus("PARTIAL");
            } else {
                sale.setPaymentStatus("PENDING");
            }

            PharmacySale updatedSale = pharmacySaleRepository.save(sale);

            System.out.println("=== Payment Processed Successfully ===");
            System.out.println("New Paid Amount: " + newPaidAmount);
            System.out.println("New Balance Due: " + newBalanceDue);
            System.out.println("New Status: " + sale.getPaymentStatus());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Payment recorded successfully",
                    "sale", convertToPharmacySaleDTO(updatedSale)
            ));
        } catch (Exception e) {
            System.err.println("=== Payment Processing Error ===");
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to record payment: " + e.getMessage()
                    ));
        }
    }

    // RETURN PHARMACY ITEMS
    @PostMapping("/{saleId}/return")
    public ResponseEntity<?> returnPharmacyItems(
            @PathVariable Long saleId,
            @RequestBody PharmacyReturnRequest request) {

        try {
            Optional<PharmacySale> saleOpt = pharmacySaleRepository.findActiveById(saleId);

            if (saleOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "Pharmacy sale not found or has been deleted"
                        ));
            }

            // Process pharmacy return
            pharmacySaleService.processPharmacyReturn(saleId, request.getItems());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Pharmacy return processed successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to process pharmacy return: " + e.getMessage()
                    ));
        }
    }

    // GET PHARMACY DEBTORS
    @GetMapping("/debtors/paginated")
    public ResponseEntity<?> getPharmacyDebtorsPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {

        try {
            // Get all unpaid sales
            List<PharmacySale> unpaidSales = pharmacySaleRepository.findActivePendingSales();

            // Group by customer (use both phone and name for unique key)
            Map<String, PharmacyDebtorDTO> debtorMap = new LinkedHashMap<>();
            long debtorId = 1;

            for (PharmacySale sale : unpaidSales) {
                if (sale.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0) continue;

                // Create unique key
                String customerKey = (sale.getCustomerPhone() != null ? sale.getCustomerPhone() : "")
                        + "_" + sale.getCustomerName();

                PharmacyDebtorDTO debtor = debtorMap.get(customerKey);

                if (debtor == null) {
                    debtor = PharmacyDebtorDTO.builder()
                            .id(debtorId++)
                            .customerName(sale.getCustomerName())
                            .customerPhone(sale.getCustomerPhone())
                            .totalDebt(BigDecimal.ZERO)
                            .lastSaleDate(sale.getSaleDate().toString())
                            .paymentStatus("PENDING")
                            .sales(new ArrayList<>())
                            .build();
                }

                // Add debt
                debtor.setTotalDebt(debtor.getTotalDebt().add(sale.getBalanceDue()));

                // Add sale
                debtor.getSales().add(convertToPharmacySaleDTO(sale));

                // Update last sale date
                if (sale.getSaleDate().isAfter(LocalDate.parse(debtor.getLastSaleDate()))) {
                    debtor.setLastSaleDate(sale.getSaleDate().toString());
                }

                // Check if overdue (30+ days)
                if (sale.getSaleDate().plusDays(30).isBefore(LocalDate.now())) {
                    debtor.setPaymentStatus("OVERDUE");
                }

                debtorMap.put(customerKey, debtor);
            }

            // Convert map to list
            List<PharmacyDebtorDTO> allDebtors = new ArrayList<>(debtorMap.values());

            // Apply filters
            List<PharmacyDebtorDTO> filteredDebtors = allDebtors.stream()
                    .filter(d -> search == null ||
                            d.getCustomerName().toLowerCase().contains(search.toLowerCase()) ||
                            (d.getCustomerPhone() != null && d.getCustomerPhone().contains(search)))
                    .filter(d -> status == null || d.getPaymentStatus().equalsIgnoreCase(status))
                    .collect(Collectors.toList());

            // Apply pagination manually
            int start = Math.min(page * size, filteredDebtors.size());
            int end = Math.min((page + 1) * size, filteredDebtors.size());

            List<PharmacyDebtorDTO> paginatedDebtors = filteredDebtors.subList(start, end);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("debtors", paginatedDebtors);
            response.put("currentPage", page);
            response.put("totalDebtors", filteredDebtors.size());
            response.put("totalPages", (int) Math.ceil((double) filteredDebtors.size() / size));
            response.put("totalOutstanding", filteredDebtors.stream()
                    .map(PharmacyDebtorDTO::getTotalDebt)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch debtors: " + e.getMessage()
                    ));
        }
    }




    // GET DEBTOR DETAILS
    @GetMapping("/debtors/{customerPhone}")
    public ResponseEntity<?> getDebtorDetails(@PathVariable String customerPhone) {
        try {
            List<PharmacySale> pendingSales = pharmacySaleRepository
                    .findAllActive(Pageable.unpaged())
                    .getContent()
                    .stream()
                    .filter(sale -> customerPhone.equals(sale.getCustomerPhone()))
                    .filter(sale -> sale.getBalanceDue().compareTo(BigDecimal.ZERO) > 0)
                    .collect(Collectors.toList());

            if (pendingSales.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "success", false,
                                "message", "No pending sales found for this customer"
                        ));
            }

            // Calculate totals
            BigDecimal totalDebt = pendingSales.stream()
                    .map(PharmacySale::getBalanceDue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Find latest sale date
            LocalDate lastSaleDate = pendingSales.stream()
                    .map(PharmacySale::getSaleDate)
                    .max(LocalDate::compareTo)
                    .orElse(LocalDate.now());

            // Check if overdue
            String paymentStatus = "PENDING";
            if (lastSaleDate.plusDays(30).isBefore(LocalDate.now())) {
                paymentStatus = "OVERDUE";
            }

            PharmacyDebtorDTO debtor = PharmacyDebtorDTO.builder()
                    .customerName(pendingSales.get(0).getCustomerName())
                    .customerPhone(customerPhone)
                    .totalDebt(totalDebt)
                    .lastSaleDate(lastSaleDate.toString())
                    .paymentStatus(paymentStatus)
                    .sales(pendingSales.stream()
                            .map(this::convertToPharmacySaleDTO)
                            .collect(Collectors.toList()))
                    .build();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "debtor", debtor
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch debtor details: " + e.getMessage()
                    ));
        }
    }

    /**
     * Get payment history for a debtor
     */
    @GetMapping("/debtors/{customerPhone}/history")
    public ResponseEntity<?> getPaymentHistory(@PathVariable String customerPhone) {
        try {
            // Get all sales for this customer
            List<PharmacySale> allSales = pharmacySaleRepository.findAllActive(Pageable.unpaged())
                    .getContent()
                    .stream()
                    .filter(sale -> customerPhone.equals(sale.getCustomerPhone()))
                    .collect(Collectors.toList());

            List<PaymentHistoryDTO> paymentHistory = allSales.stream()
                    .map(sale -> PaymentHistoryDTO.builder()
                            .saleId(sale.getId())
                            .saleDate(sale.getSaleDate())
                            .grandTotal(sale.getGrandTotal())
                            .paidAmount(sale.getPaidAmount())
                            .balanceDue(sale.getBalanceDue())
                            .paymentStatus(sale.getPaymentStatus())
                            .lastPaymentDate(sale.getPaidAmount().compareTo(BigDecimal.ZERO) > 0
                                    ? sale.getSaleDate() : null)
                            .build())
                    .sorted((a, b) -> b.getSaleDate().compareTo(a.getSaleDate()))
                    .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "paymentHistory", paymentHistory
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to fetch payment history: " + e.getMessage()
                    ));
        }
    }
    // HELPER METHODS
    private PharmacySaleDTO convertToPharmacySaleDTO(PharmacySale sale) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            PatientInfoDTO patientInfo = null;

            if (sale.getPatientInfo() != null && !sale.getPatientInfo().isEmpty()) {
                patientInfo = objectMapper.readValue(sale.getPatientInfo(), PatientInfoDTO.class);
            }

            return PharmacySaleDTO.builder()
                    .id(sale.getId())
                    .customerPhone(sale.getCustomerPhone())
                    .customerName(sale.getCustomerName())
                    .patientInfo(patientInfo)
                    .saleDate(String.valueOf(sale.getSaleDate()))
                    .totalAmount(sale.getTotalAmount())
                    .vatAmount(sale.getVatAmount())
                    .grandTotal(sale.getGrandTotal())
                    .paidAmount(sale.getPaidAmount())
                    .changeAmount(sale.getChangeAmount())
                    .balanceDue(sale.getBalanceDue())
                    .paymentMethod(sale.getPaymentMethod())
                    .profit(sale.getProfit())
                    .paymentStatus(sale.getPaymentStatus())
                    .note(sale.getNote())
                    .prescriptionVerified(sale.getPrescriptionVerified())
                    .isDeleted(sale.getIsDeleted())
                    .deletedAt(sale.getDeletedAt())
                    .items(sale.getItems().stream()
                            .map(this::convertToPharmacySaleItemDTO)
                            .collect(Collectors.toList()))
                    .build();
        } catch (Exception e) {
            // Return DTO without patient info if parsing fails
            return PharmacySaleDTO.builder()
                    .id(sale.getId())
                    .customerPhone(sale.getCustomerPhone())
                    .customerName(sale.getCustomerName())
                    .saleDate(String.valueOf(sale.getSaleDate()))
                    .totalAmount(sale.getTotalAmount())
                    .vatAmount(sale.getVatAmount())
                    .grandTotal(sale.getGrandTotal())
                    .paidAmount(sale.getPaidAmount())
                    .changeAmount(sale.getChangeAmount())
                    .balanceDue(sale.getBalanceDue())
                    .paymentMethod(sale.getPaymentMethod())
                    .profit(sale.getProfit())
                    .paymentStatus(sale.getPaymentStatus())
                    .note(sale.getNote())
                    .prescriptionVerified(sale.getPrescriptionVerified())
                    .isDeleted(sale.getIsDeleted())
                    .deletedAt(sale.getDeletedAt())
                    .items(sale.getItems().stream()
                            .map(this::convertToPharmacySaleItemDTO)
                            .collect(Collectors.toList()))
                    .build();
        }
    }

    private PharmacySaleItemDTO convertToPharmacySaleItemDTO(PharmacySaleItem item) {
        return PharmacySaleItemDTO.builder()
                .id(item.getId())
                .productId(item.getDrug().getId())
                .name(item.getDrug().getDrugName())
                .genericName(item.getDrug().getGenericName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .discountAmount(item.getDiscountAmount())
                .total(item.getTotal())
                .strength(item.getStrength())
                .dosageForm(item.getDosageForm())
                .batchNumber(item.getBatchNumber())
                .expiryDate(String.valueOf(item.getExpiryDate()))
                .prescriptionRequired(item.getPrescriptionRequired())
                .profit(item.getProfit())
                .build();
    }

    private String calculatePaymentStatus(String saleDate) {
        try {
            LocalDate saleLocalDate = LocalDate.parse(saleDate);
            LocalDate today = LocalDate.now();

            if (saleLocalDate.plusDays(30).isBefore(today)) {
                return "OVERDUE";
            } else {
                return "PENDING";
            }
        } catch (Exception e) {
            return "PENDING";
        }
    }

    private boolean isMoreRecent(String date1, String date2) {
        try {
            LocalDate localDate1 = LocalDate.parse(date1);
            LocalDate localDate2 = LocalDate.parse(date2);
            return localDate1.isAfter(localDate2);
        } catch (Exception e) {
            return false;
        }
    }
}