package com.example.munyaka.tables;



import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "drug_dispensing")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class DrugDispensing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id", nullable = false)
    @ToString.Exclude
    private Drug drug;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "patient_name", nullable = false)
    private String patientName;

    @Column(name = "patient_age")
    private Integer patientAge;

    @Column(name = "patient_gender")
    private String patientGender;

    @Column(name = "prescription_number")
    private String prescriptionNumber;

    @Column(name = "doctor_name")
    private String doctorName;

    @Column(name = "diagnosis")
    private String diagnosis;

    @Column(name = "dispensed_by")
    private String dispensedBy;

    @Column(name = "selling_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "insurance_claimed")
    private Boolean insuranceClaimed = false;

    @Column(name = "nhif_number")
    private String nhifNumber;

    @Column(name = "dispensing_date", nullable = false)
    private LocalDate dispensingDate;

    @Column(name = "notes")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}