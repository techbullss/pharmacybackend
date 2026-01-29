package com.example.munyaka.services;

import com.example.munyaka.DTO.*;
import com.example.munyaka.repository.DrugRepository;
import com.example.munyaka.repository.PharmacySaleRepository;
import com.example.munyaka.tables.Drug;
import com.example.munyaka.tables.PharmacySale;
import com.example.munyaka.tables.PharmacySaleItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PharmacySaleService {

    private final PharmacySaleRepository pharmacySaleRepository;
    private final DrugRepository drugRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public PharmacySaleReceiptResponse createPharmacySale(PharmacySaleRequest request) {
        PharmacySale sale = new PharmacySale();
        sale.setCustomerName(request.getCustomerName());
        sale.setCustomerPhone(request.getCustomerPhone());
        sale.setSaleDate(LocalDate.now());
        sale.setPaymentMethod(request.getPaymentMethod());
        sale.setPrescriptionVerified(request.getPrescriptionVerified());
        sale.setNote(request.getNote());
        sale.setIsDeleted(false);

        // Convert patient info to JSON
        if (request.getPatientInfo() != null) {
            try {
                sale.setPatientInfo(objectMapper.writeValueAsString(request.getPatientInfo()));
            } catch (Exception e) {
                // Handle JSON serialization error
            }
        }

        List<PharmacySaleItem> saleItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalProfit = BigDecimal.ZERO;
        List<PharmacyReceiptItem> receiptItems = new ArrayList<>();

        for (PharmacySaleItemRequest reqItem : request.getItems()) {
            Drug drug = drugRepository.findById(reqItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Drug not found"));

            // Validate stock
            if (drug.getStockQuantity() < reqItem.getQuantity()) {
                throw new RuntimeException("Insufficient stock for drug: " + drug.getDrugName());
            }

            // Validate prescription
            if (drug.getPrescriptionRequired() && !request.getPrescriptionVerified()) {
                throw new RuntimeException("Prescription verification required for: " + drug.getDrugName());
            }

            PharmacySaleItem saleItem = PharmacySaleItem.builder()
                    .sale(sale)
                    .drug(drug)
                    .quantity(reqItem.getQuantity())
                    .unitPrice(reqItem.getPrice())
                    .discountAmount(reqItem.getDiscountAmount())
                    .total(reqItem.getTotal())
                    .batchNumber(reqItem.getBatchNumber())
                    .expiryDate(reqItem.getExpiryDate())
                    .prescriptionRequired(reqItem.getPrescriptionRequired())
                    .strength(reqItem.getStrength())
                    .dosageForm(reqItem.getDosageForm())
                    .build();

            // Calculate profit
            BigDecimal costPrice = drug.getCostPrice();
            BigDecimal profit = reqItem.getPrice()
                    .subtract(costPrice)
                    .subtract(reqItem.getDiscountAmount() != null ?
                            reqItem.getDiscountAmount().divide(BigDecimal.valueOf(reqItem.getQuantity()), 2, RoundingMode.HALF_UP) :
                            BigDecimal.ZERO)
                    .multiply(BigDecimal.valueOf(reqItem.getQuantity()));

            saleItem.setProfit(profit);
            saleItems.add(saleItem);

            totalAmount = totalAmount.add(reqItem.getTotal());
            totalProfit = totalProfit.add(profit);

            // Update drug stock
            drug.setStockQuantity(drug.getStockQuantity() - reqItem.getQuantity());
            drug.updateStockStatus();
            drugRepository.save(drug);

            // Build receipt item
            PharmacyReceiptItem receiptItem = PharmacyReceiptItem.builder()
                    .productName(drug.getDrugName())
                    .genericName(drug.getGenericName())
                    .strength(reqItem.getStrength())
                    .dosageForm(reqItem.getDosageForm())
                    .quantity(reqItem.getQuantity())
                    .packageUnit(drug.getPackageUnit())
                    .unitPrice(reqItem.getPrice())
                    .lineTotal(reqItem.getTotal())
                    .profit(profit)
                    .batchNumber(reqItem.getBatchNumber())
                    .expiryDate(reqItem.getExpiryDate())
                    .prescriptionRequired(reqItem.getPrescriptionRequired())
                    .build();
            receiptItems.add(receiptItem);
        }

        sale.setItems(saleItems);
        sale.setTotalAmount(totalAmount);

        // Calculate VAT (16% for Kenya)
        BigDecimal vatAmount = totalAmount.multiply(new BigDecimal("0.16"))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = totalAmount.add(vatAmount);

        sale.setVatAmount(vatAmount);
        sale.setGrandTotal(grandTotal);
        sale.setProfit(totalProfit);

        // Calculate payment details
        BigDecimal amountPaid = request.getAmountPaid();
        BigDecimal changeAmount = amountPaid.subtract(grandTotal).max(BigDecimal.ZERO);
        BigDecimal balanceDue = grandTotal.subtract(amountPaid).max(BigDecimal.ZERO);

        sale.setPaidAmount(amountPaid);
        sale.setChangeAmount(changeAmount);
        sale.setBalanceDue(balanceDue);

        // Set payment status
        if (balanceDue.compareTo(BigDecimal.ZERO) == 0) {
            sale.setPaymentStatus("PAID");
        } else if (amountPaid.compareTo(BigDecimal.ZERO) == 0) {
            sale.setPaymentStatus("PENDING");
        } else if (amountPaid.compareTo(grandTotal) < 0) {
            sale.setPaymentStatus("PARTIAL");
        } else {
            sale.setPaymentStatus("OVERPAID");
        }

        PharmacySale savedSale = pharmacySaleRepository.save(sale);

        // Build response
        PharmacySaleReceiptResponse response = PharmacySaleReceiptResponse.builder()
                .id(savedSale.getId())
                .customerName(savedSale.getCustomerName())
                .customerPhone(savedSale.getCustomerPhone())
                .patientInfo(request.getPatientInfo())
                .saleDate(savedSale.getSaleDate().toString())
                .totalAmount(savedSale.getTotalAmount())
                .vatAmount(savedSale.getVatAmount())
                .grandTotal(savedSale.getGrandTotal())
                .paidAmount(savedSale.getPaidAmount())
                .change(savedSale.getChangeAmount())
                .paymentMethod(savedSale.getPaymentMethod())
                .profit(savedSale.getProfit())
                .note(savedSale.getNote())
                .prescriptionVerified(savedSale.getPrescriptionVerified())
                .items(receiptItems)
                .build();

        return response;
    }

    @Transactional
    public void processPharmacyReturn(Long saleId, List<PharmacyReturnItemDTO> returnItems) {
        PharmacySale sale = pharmacySaleRepository.findById(saleId)
                .orElseThrow(() -> new RuntimeException("Pharmacy sale not found"));

        for (PharmacyReturnItemDTO returnItem : returnItems) {
            PharmacySaleItem saleItem = sale.getItems().stream()
                    .filter(i -> i.getDrug().getId().equals(returnItem.getProductId()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException(
                            "Item not found in pharmacy sale for product " + returnItem.getProductId()
                    ));

            if (returnItem.getQuantity() > saleItem.getQuantity()) {
                throw new RuntimeException(
                        "Return quantity exceeds sold quantity for product " + returnItem.getProductId()
                );
            }

            int originalQty = saleItem.getQuantity();
            int returnQty = returnItem.getQuantity();
            Drug drug = saleItem.getDrug();

            // Apply return - reduce quantity sold
            int newQty = originalQty - returnQty;
            saleItem.setQuantity(newQty);

            // Calculate new totals for this item
            BigDecimal newItemTotal = saleItem.getUnitPrice()
                    .multiply(BigDecimal.valueOf(newQty))
                    .subtract(saleItem.getDiscountAmount() != null ? saleItem.getDiscountAmount() : BigDecimal.ZERO);
            saleItem.setTotal(newItemTotal);

            // Calculate new profit
            BigDecimal costPrice = drug.getCostPrice();
            BigDecimal profitPerUnit = saleItem.getUnitPrice()
                    .subtract(costPrice)
                    .subtract(saleItem.getDiscountAmount() != null ?
                            saleItem.getDiscountAmount().divide(BigDecimal.valueOf(saleItem.getQuantity()), 2, RoundingMode.HALF_UP) :
                            BigDecimal.ZERO);
            BigDecimal newItemProfit = profitPerUnit.multiply(BigDecimal.valueOf(newQty));
            saleItem.setProfit(newItemProfit);

            // Add notes about the return
            String returnNote = String.format(
                    "Returned %d units (Reason: %s, Condition: %s, Safety Concern: %s, Restockable: %s)",
                    returnQty,
                    returnItem.getReason(),
                    returnItem.getCondition(),
                    returnItem.getPatientSafety() ? "Yes" : "No",
                    returnItem.getRestockable() ? "Yes" : "No"
            );

            String oldNotes = saleItem.getNotes() == null ? "" : saleItem.getNotes() + " | ";
            saleItem.setNotes(oldNotes + returnNote);

            // Restore stock only if restockable
            if (returnItem.getRestockable() != null && returnItem.getRestockable()) {
                drug.setStockQuantity(drug.getStockQuantity() + returnQty);
                drug.updateStockStatus();
                drugRepository.save(drug);
            }

            // Log non-restockable returns for audit
            if (returnItem.getRestockable() != null && !returnItem.getRestockable()) {
                System.out.println("Non-restockable return logged: " + drug.getDrugName() +
                        ", Reason: " + returnItem.getReason() +
                        ", Condition: " + returnItem.getCondition());
            }
        }

        // Recalculate ENTIRE sale totals
        BigDecimal newTotal = sale.getItems().stream()
                .map(PharmacySaleItem::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        sale.setTotalAmount(newTotal);

        // Recalculate VAT and grand total
        BigDecimal newVat = newTotal.multiply(new BigDecimal("0.16"))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal newGrandTotal = newTotal.add(newVat);
        sale.setVatAmount(newVat);
        sale.setGrandTotal(newGrandTotal);

        // Recalculate ENTIRE sale profit
        BigDecimal newProfit = sale.getItems().stream()
                .map(PharmacySaleItem::getProfit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        sale.setProfit(newProfit);

        // Recalculate balance
        BigDecimal paid = sale.getPaidAmount() != null ? sale.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal newBalance = newGrandTotal.subtract(paid).max(BigDecimal.ZERO);
        sale.setBalanceDue(newBalance);

        // Set change amount if overpaid
        if (paid.compareTo(newGrandTotal) > 0) {
            sale.setChangeAmount(paid.subtract(newGrandTotal));
        } else {
            sale.setChangeAmount(BigDecimal.ZERO);
        }

        // Payment status logic
        boolean allItemsReturned = sale.getItems().stream().allMatch(i -> i.getQuantity() == 0);

        if (allItemsReturned) {
            sale.setTotalAmount(BigDecimal.ZERO);
            sale.setVatAmount(BigDecimal.ZERO);
            sale.setGrandTotal(BigDecimal.ZERO);
            sale.setBalanceDue(BigDecimal.ZERO);
            sale.setProfit(BigDecimal.ZERO);
            sale.setPaymentStatus("GOODS_RETURNED");
        } else if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
            sale.setPaymentStatus("PAID");
        } else if (newBalance.compareTo(BigDecimal.ZERO) > 0 && paid.compareTo(BigDecimal.ZERO) > 0) {
            sale.setPaymentStatus("PARTIALLY_PAID");
        } else {
            sale.setPaymentStatus("UNPAID");
        }

        pharmacySaleRepository.save(sale);
    }

    @Transactional
    public PharmacySaleReceiptResponse updatePharmacySale(Long saleId, PharmacySaleEditRequest request) {
        PharmacySale sale = pharmacySaleRepository.findById(saleId)
                .orElseThrow(() -> new RuntimeException("Pharmacy sale not found"));

        // Update basic info
        if (request.getCustomerName() != null) {
            sale.setCustomerName(request.getCustomerName());
        }
        if (request.getCustomerPhone() != null) {
            sale.setCustomerPhone(request.getCustomerPhone());
        }
        if (request.getPaymentMethod() != null) {
            sale.setPaymentMethod(request.getPaymentMethod());
        }
        if (request.getSaleDate() != null) {
            sale.setSaleDate(LocalDate.parse(request.getSaleDate()));
        }
        if (request.getPrescriptionVerified() != null) {
            sale.setPrescriptionVerified(request.getPrescriptionVerified());
        }
        if (request.getNote() != null) {
            sale.setNote(request.getNote());
        }

        // Update patient info
        if (request.getPatientInfo() != null) {
            try {
                sale.setPatientInfo(objectMapper.writeValueAsString(request.getPatientInfo()));
            } catch (Exception e) {
                // Handle JSON serialization error
            }
        }

        // Update items if provided
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            // First, restore stock from existing items
            for (PharmacySaleItem existingItem : sale.getItems()) {
                Drug drug = existingItem.getDrug();
                drug.setStockQuantity(drug.getStockQuantity() + existingItem.getQuantity());
                drug.updateStockStatus();
                drugRepository.save(drug);
            }

            // Clear existing items
            sale.getItems().clear();

            BigDecimal newTotal = BigDecimal.ZERO;
            BigDecimal newProfit = BigDecimal.ZERO;

            // Add new/updated items
            for (PharmacySaleItemRequest itemRequest : request.getItems()) {
                Drug drug = drugRepository.findById(itemRequest.getProductId())
                        .orElseThrow(() -> new RuntimeException(
                                "Drug not found: " + itemRequest.getProductId()));

                // Check stock availability
                if (drug.getStockQuantity() < itemRequest.getQuantity()) {
                    throw new RuntimeException("Insufficient stock for drug: " + drug.getDrugName());
                }

                PharmacySaleItem saleItem = PharmacySaleItem.builder()
                        .sale(sale)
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

                // Calculate profit
                BigDecimal costPrice = drug.getCostPrice();
                BigDecimal profit = itemRequest.getPrice()
                        .subtract(costPrice)
                        .subtract(itemRequest.getDiscountAmount() != null ?
                                itemRequest.getDiscountAmount().divide(BigDecimal.valueOf(itemRequest.getQuantity()), 2, RoundingMode.HALF_UP) :
                                BigDecimal.ZERO)
                        .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

                saleItem.setProfit(profit);
                sale.getItems().add(saleItem);

                // Update totals
                newTotal = newTotal.add(itemRequest.getTotal());
                newProfit = newProfit.add(profit);

                // Update drug stock
                drug.setStockQuantity(drug.getStockQuantity() - itemRequest.getQuantity());
                drug.updateStockStatus();
                drugRepository.save(drug);
            }

            sale.setTotalAmount(newTotal);

            // Recalculate VAT and grand total
            BigDecimal newVat = newTotal.multiply(new BigDecimal("0.16"))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal newGrandTotal = newTotal.add(newVat);

            sale.setVatAmount(newVat);
            sale.setGrandTotal(newGrandTotal);
            sale.setProfit(newProfit);
        }

        // Update payment information if provided
        if (request.getPaidAmount() != null) {
            BigDecimal grandTotal = sale.getGrandTotal() != null ?
                    sale.getGrandTotal() : BigDecimal.ZERO;
            BigDecimal paidAmount = request.getPaidAmount();
            BigDecimal balance = grandTotal.subtract(paidAmount);

            sale.setPaidAmount(paidAmount);
            sale.setBalanceDue(balance);
            sale.setChangeAmount(balance.compareTo(BigDecimal.ZERO) < 0 ?
                    balance.abs() : BigDecimal.ZERO);

            // Update payment status based on new payment
            if (paidAmount.compareTo(BigDecimal.ZERO) == 0) {
                sale.setPaymentStatus("PENDING");
            } else if (paidAmount.compareTo(grandTotal) < 0) {
                sale.setPaymentStatus("PARTIAL");
            } else if (paidAmount.compareTo(grandTotal) == 0) {
                sale.setPaymentStatus("PAID");
            } else {
                sale.setPaymentStatus("OVERPAID");
            }
        }

        PharmacySale savedSale = pharmacySaleRepository.save(sale);

        // Build receipt items for response
        List<PharmacyReceiptItem> receiptItems = savedSale.getItems().stream()
                .map(item -> PharmacyReceiptItem.builder()
                        .productName(item.getDrug().getDrugName())
                        .genericName(item.getDrug().getGenericName())
                        .strength(item.getStrength())
                        .dosageForm(item.getDosageForm())
                        .quantity(item.getQuantity())
                        .packageUnit(item.getDrug().getPackageUnit())
                        .unitPrice(item.getUnitPrice())
                        .lineTotal(item.getTotal())
                        .profit(item.getProfit())
                        .batchNumber(item.getBatchNumber())
                        .expiryDate(item.getExpiryDate())
                        .prescriptionRequired(item.getPrescriptionRequired())
                        .build())
                .collect(Collectors.toList());

        // Parse patient info for response
        PatientInfoDTO patientInfo = null;
        if (sale.getPatientInfo() != null && !sale.getPatientInfo().isEmpty()) {
            try {
                patientInfo = objectMapper.readValue(sale.getPatientInfo(), PatientInfoDTO.class);
            } catch (Exception e) {
                // Handle JSON parsing error
            }
        }

        // Build response
        return PharmacySaleReceiptResponse.builder()
                .id(savedSale.getId())
                .customerName(savedSale.getCustomerName())
                .customerPhone(savedSale.getCustomerPhone())
                .patientInfo(patientInfo)
                .saleDate(savedSale.getSaleDate().toString())
                .totalAmount(savedSale.getTotalAmount())
                .vatAmount(savedSale.getVatAmount())
                .grandTotal(savedSale.getGrandTotal())
                .paidAmount(savedSale.getPaidAmount())
                .change(savedSale.getChangeAmount())
                .paymentMethod(savedSale.getPaymentMethod())
                .profit(savedSale.getProfit())
                .note(savedSale.getNote())
                .prescriptionVerified(savedSale.getPrescriptionVerified())
                .items(receiptItems)
                .build();
    }

    @Transactional
    public void recordPharmacyPayment(Long saleId, BigDecimal paymentAmount) {
        PharmacySale sale = pharmacySaleRepository.findById(saleId)
                .orElseThrow(() -> new RuntimeException("Pharmacy sale not found"));

        if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero");
        }

        // Update paid amount and balance due
        BigDecimal newPaidAmount = sale.getPaidAmount().add(paymentAmount);
        BigDecimal newBalanceDue = sale.getGrandTotal().subtract(newPaidAmount);

        sale.setPaidAmount(newPaidAmount);
        sale.setBalanceDue(newBalanceDue);

        // Update payment status
        if (newBalanceDue.compareTo(BigDecimal.ZERO) <= 0) {
            sale.setPaymentStatus("PAID");
            sale.setChangeAmount(newBalanceDue.abs());
        } else {
            sale.setPaymentStatus("PENDING");
        }

        pharmacySaleRepository.save(sale);
    }

    @Transactional
    public void updatePharmacyStockFromSale(Long saleId) {
        PharmacySale sale = pharmacySaleRepository.findById(saleId)
                .orElseThrow(() -> new RuntimeException("Pharmacy sale not found"));

        for (PharmacySaleItem item : sale.getItems()) {
            Drug drug = item.getDrug();
            int newStock = drug.getStockQuantity() - item.getQuantity();

            if (newStock < 0) {
                throw new RuntimeException("Insufficient stock for drug: " + drug.getDrugName());
            }

            drug.setStockQuantity(newStock);
            drug.updateStockStatus();
            drugRepository.save(drug);
        }
    }

    public BigDecimal calculateSaleProfit(PharmacySale sale) {
        return sale.getItems().stream()
                .map(PharmacySaleItem::getProfit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateSaleVat(PharmacySale sale) {
        return sale.getTotalAmount()
                .multiply(new BigDecimal("0.16"))
                .setScale(2, RoundingMode.HALF_UP);
    }
}